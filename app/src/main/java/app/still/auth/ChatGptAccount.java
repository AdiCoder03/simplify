package app.still.auth;

import android.content.Context;
import org.json.*;
import java.util.*;

/** OAuth session and profile management, independent of the task executor and UI. */
public final class ChatGptAccount implements AccountSession {
    public static final String RESOURCE="https://api.openai.com/v1",TOKEN="https://auth.openai.com/api/accounts/oauth/token";
    private static ChatGptAccount instance;
    private final CredentialVault vault; private final HttpsTransport transport;
    private final Object refreshGate=new Object();
    public static synchronized ChatGptAccount get(Context context) { if(instance==null) instance=new ChatGptAccount(new CredentialVault(context.getApplicationContext()),HttpsTransport.system()); return instance; }
    public ChatGptAccount(CredentialVault vault,HttpsTransport transport) { this.vault=vault; this.transport=transport; }
    private JSONObject profiles(JSONObject root) throws JSONException { if(!root.has("profiles")) root.put("profiles",new JSONObject()); return root.getJSONObject("profiles"); }
    private JSONObject active(JSONObject root) { return root.optJSONObject("profiles")==null?null:root.optJSONObject("profiles").optJSONObject(root.optString("active","")); }
    public synchronized String hostId() throws JSONException { JSONObject root=vault.read(); if(!root.has("host")) { root.put("host","urn:uuid:"+UUID.randomUUID()); vault.write(root); } return root.getString("host"); }
    public synchronized String clientForSignIn(boolean newAccount) {
        JSONObject root=vault.read(); if(newAccount) return "dynamic_agent_client";
        String pending=root.optString("pending_client",""); if(!pending.isEmpty()) return pending;
        JSONObject account=active(root); return account==null?"dynamic_agent_client":account.optString("client_id","dynamic_agent_client");
    }
    public synchronized void saveIssuedClient(String client) throws JSONException { JSONObject root=vault.read(); root.put("pending_client",client); vault.write(root); }
    public synchronized boolean connected() { JSONObject profile=active(vault.read()); return profile!=null&&!profile.optString("access_token","").isEmpty()&&sharing(profile); }
    public synchronized String label() { JSONObject profile=active(vault.read()); return profile==null?"Not connected":profile.optString("label","ChatGPT account"); }
    public synchronized List<String[]> listProfiles() {
        JSONObject root=vault.read(),profiles=root.optJSONObject("profiles"); List<String[]> result=new ArrayList<>(); if(profiles==null) return result;
        Iterator<String> keys=profiles.keys(); while(keys.hasNext()) { String id=keys.next(); JSONObject profile=profiles.optJSONObject(id); if(profile!=null) result.add(new String[]{id,profile.optString("label","ChatGPT account")+" · "+(result.size()+1)}); } return result;
    }
    public synchronized void select(String client) throws JSONException { JSONObject root=vault.read(); if(!profiles(root).has(client)) throw new IllegalArgumentException("Unknown account"); root.put("active",client); vault.write(root); }
    public void completeSignIn(OAuthAttempt attempt,String requestedClient,Map<String,String> callback) throws Exception {
        String client=callback.getOrDefault("client_id",requestedClient);
        if(client.equals("dynamic_agent_client")||client.isBlank()||client.length()>200||(!requestedClient.equals("dynamic_agent_client")&&!client.equals(requestedClient))) throw new SecurityException("The returned account registration did not match.");
        saveIssuedClient(client);
        JSONObject tokens=token(Map.of("grant_type","authorization_code","client_id",client,"code",callback.get("code"),"code_verifier",attempt.verifier,"redirect_uri",attempt.redirectUri,"resource",RESOURCE));
        JSONObject discovery=HttpsTransport.json(transport,"GET","https://auth.openai.com/.well-known/openid-configuration",Map.of(),null);
        if(!discovery.getString("issuer").equals("https://auth.openai.com")) throw new SecurityException("Unexpected identity issuer");
        String jwksUrl=discovery.getString("jwks_uri");
        if(!jwksUrl.startsWith("https://auth.openai.com/")) throw new SecurityException("Unexpected signing-key address");
        JSONObject keys=HttpsTransport.json(transport,"GET",jwksUrl,Map.of(),null);
        JSONObject identity=OidcVerifier.verify(tokens.getString("id_token"),client,attempt.nonce,keys,System.currentTimeMillis()/1000);
        synchronized(this) {
            if(Thread.currentThread().isInterrupted()) throw new InterruptedException("Sign-in cancelled");
            JSONObject root=vault.read(),old=profiles(root).optJSONObject(client);
            if(old!=null&&(!old.optString("subject").equals(identity.getString("sub"))||!old.optString("issuer").equals(identity.getString("iss")))) throw new SecurityException("The signed-in identity differs from the saved account.");
            JSONObject profile=old==null?new JSONObject():new JSONObject(old.toString());
            profile.put("client_id",client).put("subject",identity.getString("sub")).put("issuer",identity.getString("iss"));
            profile.put("label",identity.optBoolean("email_verified",false)?identity.optString("email","ChatGPT account"):"ChatGPT account");
            updateTokens(profile,tokens,false);
            profiles(root).put(client,profile); root.put("active",client); root.remove("pending_client"); vault.write(root);
        }
    }
    private JSONObject token(Map<String,String> parameters) throws Exception { return HttpsTransport.json(transport,"POST",TOKEN,Map.of("Content-Type","application/x-www-form-urlencoded"),HttpsTransport.form(parameters)); }
    private static boolean sharing(JSONObject profile) { return Arrays.asList(profile.optString("scope","").split(" +")).contains("chatgpt.tokens.use.direct"); }
    private void updateTokens(JSONObject profile,JSONObject tokens,boolean refresh) throws JSONException {
        if(!tokens.optString("token_type","Bearer").equalsIgnoreCase("Bearer")) throw new SecurityException("Unsupported credential type");
        String access=tokens.getString("access_token"); if(access.isBlank()||access.length()>32000) throw new SecurityException("Invalid access token");
        long seconds=tokens.getLong("expires_in"); if(seconds<1||seconds>86400) throw new SecurityException("Invalid credential expiry");
        profile.put("access_token",access).put("expires_at",System.currentTimeMillis()+seconds*1000);
        if(tokens.has("refresh_token")) profile.put("refresh_token",tokens.getString("refresh_token"));
        if(tokens.has("id_token")) profile.put("id_token",tokens.getString("id_token"));
        if(tokens.has("scope")) profile.put("scope",tokens.getString("scope")); else if(!refresh) throw new SecurityException("Granted permissions were not returned.");
        if(!sharing(profile)) throw new SecurityException("ChatGPT plan usage was not enabled. Reconnect and approve plan usage.");
    }
    /** Serialized refresh protects rotating credentials. No automatic retries of failed model actions. */
    public String accessToken() throws Exception { synchronized(refreshGate) { return accessTokenLocked(); } }
    private String accessTokenLocked() throws Exception {
        JSONObject root=vault.read(),profile=active(root); if(profile==null||!sharing(profile)||profile.optString("access_token").isBlank()) throw new IllegalStateException("Connect your ChatGPT plan first.");
        if(profile.optLong("expires_at")<System.currentTimeMillis()+60000) {
            String refresh=profile.optString("refresh_token",""); if(refresh.isEmpty()) throw new IllegalStateException("Sign in again to renew your ChatGPT connection.");
            JSONObject tokens=token(Map.of("grant_type","refresh_token","client_id",profile.getString("client_id"),"refresh_token",refresh,"resource",RESOURCE));
            synchronized(this) {
                JSONObject current=vault.read(),saved=profiles(current).optJSONObject(profile.getString("client_id"));
                if(saved==null||!saved.optString("refresh_token").equals(refresh)) throw new IllegalStateException("Your account connection changed. Try the request again.");
                updateTokens(saved,tokens,true); vault.write(current); profile=saved;
            }
        }
        return profile.getString("access_token");
    }
    public synchronized String selectedModel() { JSONObject profile=active(vault.read()); return profile==null?"":profile.optString("model",""); }
    public synchronized void selectModel(String model) throws JSONException { JSONObject root=vault.read(),profile=active(root); if(profile==null) throw new IllegalStateException("No account connected"); profile.put("model",model); vault.write(root); }
    public boolean signOut() {
        JSONObject root=vault.read(),profile=active(root); if(profile==null) return true; boolean revoked=true;
        try {
            String refresh=profile.optString("refresh_token","");
            if(!refresh.isEmpty()) {
                JSONObject metadata=HttpsTransport.json(transport,"GET","https://auth.openai.com/.well-known/openid-configuration",Map.of(),null);
                String endpoint=metadata.getString("revocation_endpoint"); if(!endpoint.startsWith("https://auth.openai.com/")) throw new SecurityException("Untrusted revocation address");
                String form=HttpsTransport.form(Map.of("token",refresh,"token_type_hint","refresh_token","client_id",profile.getString("client_id")));
                try(HttpsTransport.Reply reply=transport.send("POST",endpoint,Map.of("Content-Type","application/x-www-form-urlencoded"),form.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { revoked=reply.status==200; }
            }
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("ChatGptAccount","catch_1",e); revoked=false; }
        synchronized(this) {
            JSONObject latest=vault.read(),saved=latest.optJSONObject("profiles").optJSONObject(profile.optString("client_id"));
            if(saved!=null) for(String key:new String[]{"access_token","refresh_token","id_token","scope","expires_at","model"}) saved.remove(key);
            vault.write(latest);
        }
        return revoked;
    }
}
