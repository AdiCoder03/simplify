package app.still;

import android.content.Context;
import app.still.agent.*;
import app.still.auth.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Deterministic contract/integration checks. Never connects to a real model or user account. */
final class AgentChecks {
    private static final ZonedDateTime NOW=ZonedDateTime.of(2030,1,2,10,0,0,0,ZoneId.of("Asia/Kolkata"));
    private static void check(boolean condition,String message) { if(!condition) throw new AssertionError(message); }
    interface Checked { void run() throws Exception; }
    private static void rejects(Checked action,String message) throws Exception { boolean rejected=false; try { action.run(); } catch(Exception e) { rejected=true; } check(rejected,message); }
    static final class MemoryRepository implements AgentRepository {
        List<Task> tasks=new ArrayList<>(); SortedMap<String,String> defaults=new TreeMap<>(); int next=1,version; final Map<String,JSONObject> receipts=new HashMap<>(); boolean fail;
        public State load() { List<Task> copy=new ArrayList<>(); for(Task t:tasks) copy.add(Task.from(t.json())); return new State(copy,new TreeMap<>(defaults),next,Integer.toString(version)); }
        public JSONObject receipt(String id) { return receipts.get(id); }
        public void commit(State state,String id,JSONObject receipt) { if(fail) throw new IllegalStateException("Simulated storage failure"); tasks=state.tasks; defaults=state.defaults; next=state.nextId; version++; receipts.put(id,receipt); }
    }
    static final class Scheduler implements ReminderScheduler {
        int calls; boolean armed=true;
        public void cancel(int id) { calls++; }
        public boolean schedule(Task task) { calls++; return armed; }
        public void refresh() { calls++; }
    }
    private static AgentPlan plan(String actions) throws JSONException { return AgentPlan.parse("{\"version\":1,\"actions\":"+actions+",\"answer\":\"\",\"assumptions\":[]}"); }
    private static String create() { return "{\"tool\":\"create_task\",\"args\":{\"title\":\"TEST · Read\",\"due_at\":\"2030-01-03T09:00:00+05:30\",\"repeat\":\"daily\"}}"; }
    static List<String> run(Context context) throws Exception {
        List<String> passed=new ArrayList<>();
        MemoryRepository repository=new MemoryRepository(); Scheduler scheduler=new Scheduler(); ActionExecutor executor=new ActionExecutor(repository,scheduler,ActionRegistry.standard());
        String request=UUID.randomUUID().toString(); String revision=repository.load().revision;
        executor.execute(request,revision,plan("["+create()+"]"),NOW); executor.execute(request,revision,plan("["+create()+"]"),NOW);
        check(repository.tasks.size()==1&&repository.tasks.get(0).daily,"Idempotent daily task creation");
        int before=repository.tasks.size(),counter=repository.next,sideEffects=scheduler.calls;
        rejects(()->executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("["+create()+",{\"tool\":\"delete_everything\",\"args\":{}}]"),NOW),"Reject entire invalid batch");
        check(repository.tasks.size()==before&&repository.next==counter&&scheduler.calls==sideEffects,"Invalid batch has zero effects");
        rejects(()->executor.execute(UUID.randomUUID().toString(),"stale",plan("["+create()+"]"),NOW),"Reject stale context");
        passed.add("Agent batch validation, stale-context rejection and duplicate protection");

        repository.fail=true; int receiptCount=repository.receipts.size();
        rejects(()->executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("["+create()+"]"),NOW),"Storage failure surfaces");
        check(scheduler.calls==sideEffects&&repository.receipts.size()==receiptCount,"No alarm effects before durable commit"); repository.fail=false;
        scheduler.armed=false; JSONObject warning=executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("[]"),NOW); check(warning.has("warning"),"Alarm failure is reported"); scheduler.armed=true;
        passed.add("Storage failure isolation and honest alarm-delivery warnings");

        executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("[{\"tool\":\"set_preference\",\"args\":{\"key\":\"snooze_minutes\",\"value\":\"25\"}},{\"tool\":\"snooze_task\",\"args\":{\"task_id\":1}}]"),NOW);
        check(repository.tasks.get(0).due==NOW.plusMinutes(25).toInstant().toEpochMilli(),"Saved default is used by snooze");
        int anchor=repository.tasks.get(0).dailyHour;
        executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("[{\"tool\":\"complete_task\",\"args\":{\"task_id\":1}}]"),NOW);
        check(repository.tasks.get(0).dailyHour==anchor&&repository.tasks.get(0).state.equals("scheduled"),"Daily anchor retained");
        rejects(()->executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("[{\"tool\":\"set_preference\",\"args\":{\"key\":\"security\",\"value\":\"off\"}}]"),NOW),"Security settings not agent tools");
        rejects(()->executor.execute(UUID.randomUUID().toString(),repository.load().revision,plan("[{\"tool\":\"reschedule_task\",\"args\":{\"task_id\":1,\"due_at\":\"2030-01-03T09:00:00\"}}]"),NOW),"Ambiguous dates rejected");
        rejects(()->AgentPlan.parse("{\"version\":2,\"actions\":[],\"answer\":\"\",\"assumptions\":[]}"),"Protocol version checked");
        passed.add("Saved preferences, snooze, recurrence and tool-boundary checks");

        MemoryRepository removedRepo=new MemoryRepository(); Scheduler removedScheduler=new Scheduler();
        ActionExecutor removedExecutor=new ActionExecutor(removedRepo,removedScheduler,ActionRegistry.standard());
        removedExecutor.execute(UUID.randomUUID().toString(),removedRepo.load().revision,plan("["+create()+"]"),NOW);
        String deleteId=UUID.randomUUID().toString(),deleteRevision=removedRepo.load().revision;
        AgentPlan deletion=plan("[{\"tool\":\"delete_task\",\"args\":{\"task_id\":1}}]");
        removedExecutor.execute(deleteId,deleteRevision,deletion,NOW);
        check(removedRepo.tasks.get(0).state.equals("deleted"),"Removal persisted without erasing record");
        JSONObject removedContext=new PlanningContext("restore",removedRepo.load(),NOW,new JSONArray()).json();
        check(removedContext.getJSONArray("tasks").length()==0&&removedContext.getJSONArray("removed_tasks").length()==1,"Removed tasks separated from open planning context");
        removedExecutor.execute(deleteId,deleteRevision,deletion,NOW);
        rejects(()->removedExecutor.execute(UUID.randomUUID().toString(),removedRepo.load().revision,plan("[{\"tool\":\"snooze_task\",\"args\":{\"task_id\":1}}]"),NOW),"Removed reminder cannot be snoozed");
        removedExecutor.execute(UUID.randomUUID().toString(),removedRepo.load().revision,plan("[{\"tool\":\"restore_task\",\"args\":{\"task_id\":1,\"due_at\":\"2030-01-04T08:00:00+05:30\"}}]"),NOW);
        check(removedRepo.tasks.get(0).state.equals("scheduled")&&removedRepo.tasks.get(0).dailyHour==8,"Daily removal is recoverable with new anchor");
        int removedEffects=removedScheduler.calls;
        rejects(()->removedExecutor.execute(UUID.randomUUID().toString(),removedRepo.load().revision,plan("[{\"tool\":\"delete_task\",\"args\":{\"task_id\":1}},{\"tool\":\"snooze_task\",\"args\":{\"task_id\":1}}]"),NOW),"Invalid removal batch rejected atomically");
        check(removedRepo.tasks.get(0).state.equals("scheduled")&&removedScheduler.calls==removedEffects,"Rejected deletion leaves reminder and alarms intact");
        passed.add("Recoverable removal, restoration, duplicate retry and atomic invalid batches");

        AgentPlan expected=plan("["+create()+"]"); String json=new JSONObject().put("version",1).put("actions",new JSONArray().put(new JSONObject().put("tool","create_task").put("args",expected.actions.get(0).args))).put("answer","").put("assumptions",new JSONArray()).toString();
        JSONObject completed=new JSONObject().put("type","response.completed").put("response",new JSONObject().put("status","completed").put("output",new JSONArray().put(new JSONObject().put("type","message").put("content",new JSONArray().put(new JSONObject().put("type","output_text").put("text",json))))));
        String stream="data: {\"type\":\"response.output_text.delta\",\"delta\":\"partial\"}\n\ndata: "+completed+"\n\n";
        check(AgentPlan.parse(ResponseStream.read(bytes(stream))).actions.size()==1,"Completed SSE plan decoded");
        rejects(()->ResponseStream.read(bytes("data: {\"type\":\"response.output_text.delta\",\"delta\":\"partial\"}\n\n")),"Partial output rejected");
        rejects(()->ResponseStream.read(bytes("data: {\"type\":\"response.failed\",\"response\":{\"error\":{\"code\":\"subscription_sharing_usage_limit_exceeded\"}}}\n\n")),"Late plan-limit failure rejected");
        passed.add("Streaming completion, interruption and subscription-limit handling");

        final List<JSONObject> requests=new ArrayList<>();
        AccountSession fakeSession=new AccountSession() { String model=""; public String accessToken() { return "synthetic-test-token"; } public String selectedModel() { return model; } public void selectModel(String value) { model=value; } };
        HttpsTransport transport=(method,url,headers,body)->{
            check(headers.get("Authorization").equals("Bearer synthetic-test-token"),"OAuth bearer header");
            if(url.endsWith("/models")) return reply("{\"models\":[{\"slug\":\"test-model\",\"display_name\":\"Test\",\"visibility\":\"list\"}]}");
            check(url.equals("https://api.openai.com/v1/responses"),"Public Responses endpoint only"); requests.add(new JSONObject(new String(body,StandardCharsets.UTF_8))); return reply(stream);
        };
        AgentPlan providerPlan=new ChatGptProvider(fakeSession,transport).plan(new PlanningContext("Read tomorrow",repository.load(),NOW,new JSONArray()));
        check(providerPlan.actions.size()==1&&!requests.get(0).getBoolean("store")&&requests.get(0).getBoolean("stream"),"Phone-to-provider subscription request");
        check(requests.get(0).getString("model").equals("test-model")&&requests.get(0).getJSONObject("text").getJSONObject("format").getBoolean("strict"),"Model discovery and strict contract");
        rejects(()->HttpsTransport.system().send("POST","http://untrusted.invalid",Map.of("Authorization","Bearer synthetic-test-token"),new byte[0]),"Transport rejects untrusted destinations");
        passed.add("Mock subscription provider, account model discovery and HTTPS boundary");

        KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA"); generator.initialize(2048); KeyPair pair=generator.generateKeyPair();
        RSAPublicKey publicKey=(RSAPublicKey)pair.getPublic(); JSONObject key=new JSONObject().put("kid","fixture").put("kty","RSA").put("alg","RS256").put("use","sig").put("n",unsigned(publicKey.getModulus().toByteArray())).put("e",unsigned(publicKey.getPublicExponent().toByteArray()));
        JSONObject jwks=new JSONObject().put("keys",new JSONArray().put(key)); long now=System.currentTimeMillis()/1000;
        JSONObject claims=new JSONObject().put("iss","https://auth.openai.com").put("aud","oaiapp_test").put("sub","synthetic-user").put("exp",now+3600).put("iat",now).put("nonce","expected-nonce").put("email","fixture@example.invalid").put("email_verified",true);
        String jwt=sign(pair,claims); check(OidcVerifier.verify(jwt,"oaiapp_test","expected-nonce",jwks,now).getString("sub").equals("synthetic-user"),"Valid signed identity");
        rejects(()->OidcVerifier.verify(jwt,"wrong-client","expected-nonce",jwks,now),"Wrong audience rejected");
        rejects(()->OidcVerifier.verify(jwt,"oaiapp_test","wrong-nonce",jwks,now),"Wrong nonce rejected");
        rejects(()->OidcVerifier.verify(jwt,"oaiapp_test","expected-nonce",jwks,now+7200),"Expired identity rejected");
        String forged=jwt.substring(0,jwt.lastIndexOf('.')+1)+Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[256]);
        rejects(()->OidcVerifier.verify(forged,"oaiapp_test","expected-nonce",jwks,now),"Forged signature rejected");
        passed.add("Cryptographic OIDC signature, issuer, audience, nonce and expiry validation");

        try(OAuthAttempt attempt=new OAuthAttempt()) {
            String url=attempt.authorizationUrl("dynamic_agent_client","urn:uuid:"+UUID.randomUUID()); Map<String,String> parameters=OAuthAttempt.parseQuery(URI.create(url).getRawQuery());
            check(parameters.get("redirect_uri").startsWith("http://127.0.0.1:")&&parameters.get("redirect_uri").endsWith("/auth/callback"),"Exact loopback callback");
            check(parameters.get("code_challenge_method").equals("S256")&&parameters.get("agent_name_hint").equals("Simplify"),"PKCE and stable app name");
            ExecutorService worker=Executors.newSingleThreadExecutor(); Future<Map<String,String>> callback=worker.submit(attempt::await);
            try {
                callback(attempt.redirectUri,"wrong-state"); check(!callback.isDone(),"Wrong state cannot complete sign-in");
                callback(attempt.redirectUri,attempt.state); check(callback.get(5,TimeUnit.SECONDS).get("code").equals("fixture-code"),"Bound callback accepted");
            } finally { worker.shutdownNow(); }
        }
        rejects(()->OAuthAttempt.parseQuery("state=a&state=b"),"Duplicate callback fields rejected");
        passed.add("Loopback callback, PKCE, state binding and duplicate-parameter rejection");

        String testStore="still_test_credentials"; context.getSharedPreferences(testStore,0).edit().clear().commit(); CredentialVault vault=new CredentialVault(context,testStore,"still_test_credentials_key");
        try(OAuthAttempt attempt=new OAuthAttempt()) {
            claims.put("nonce",attempt.nonce); String idToken=sign(pair,claims);
            HttpsTransport authTransport=(method,url,headers,body)->{
                if(url.endsWith("openid-configuration")) return reply("{\"issuer\":\"https://auth.openai.com\",\"jwks_uri\":\"https://auth.openai.com/.well-known/jwks.json\",\"revocation_endpoint\":\"https://auth.openai.com/api/accounts/oauth/revoke\"}");
                if(url.endsWith("jwks.json")) return reply(jwks.toString());
                if(url.endsWith("/revoke")) return reply("");
                Map<String,String> form=OAuthAttempt.parseQuery(new String(body,StandardCharsets.UTF_8)); check(form.get("client_id").equals("oaiapp_test"),"Issued client used for exchange");
                boolean refresh=form.get("grant_type").equals("refresh_token");
                if(!refresh) check(form.get("code_verifier").equals(attempt.verifier)&&form.get("redirect_uri").equals(attempt.redirectUri),"PKCE verifier and exact redirect exchange");
                return reply(new JSONObject().put("token_type","Bearer").put("access_token",refresh?"rotated-test-access":"synthetic-test-access").put("refresh_token",refresh?"rotated-test-refresh":"synthetic-test-refresh").put("id_token",idToken).put("scope","openid email offline_access resource.invoke chatgpt.tokens.use.direct").put("expires_in",refresh?3600:30).toString());
            };
            ChatGptAccount account=new ChatGptAccount(vault,authTransport); String host=account.hostId(); check(host.equals(account.hostId()),"Stable host identity");
            account.completeSignIn(attempt,"dynamic_agent_client",Map.of("client_id","oaiapp_test","code","fixture-code")); check(account.connected(),"Validated connection stored");
            String encrypted=context.getSharedPreferences(testStore,0).getString("vault",""); check(!encrypted.contains("synthetic-test-access")&&!encrypted.contains("fixture@example.invalid"),"Tokens encrypted at rest");
            check(account.accessToken().equals("rotated-test-access"),"Near-expiry session refreshed"); check(vault.read().getJSONObject("profiles").getJSONObject("oaiapp_test").getString("refresh_token").equals("rotated-test-refresh"),"Rotating token saved atomically");
            check(account.signOut()&&!account.connected(),"Revocation and local sign-out"); check(account.clientForSignIn(false).equals("oaiapp_test")&&account.hostId().equals(host),"Registration retained after logout");
        } finally { context.getSharedPreferences(testStore,0).edit().clear().commit(); }
        passed.add("Mock OAuth exchange, encrypted vault, serialized refresh and sign-out");
        return passed;
    }
    private static ByteArrayInputStream bytes(String value) { return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8)); }
    private static HttpsTransport.Reply reply(String value) { return new HttpsTransport.Reply(200,bytes(value),()->{}); }
    private static String unsigned(byte[] bytes) { if(bytes.length>1&&bytes[0]==0) bytes=Arrays.copyOfRange(bytes,1,bytes.length); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private static String sign(KeyPair pair,JSONObject claims) throws Exception { String head=Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"RS256\",\"kid\":\"fixture\"}".getBytes(StandardCharsets.UTF_8)),body=Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().getBytes(StandardCharsets.UTF_8)); Signature signature=Signature.getInstance("SHA256withRSA"); signature.initSign(pair.getPrivate()); signature.update((head+"."+body).getBytes(StandardCharsets.US_ASCII)); return head+"."+body+"."+Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign()); }
    private static void callback(String redirect,String state) throws Exception { URI uri=URI.create(redirect); try(Socket socket=new Socket("127.0.0.1",uri.getPort())) { socket.setSoTimeout(3000); socket.getOutputStream().write(("GET /auth/callback?state="+state+"&code=fixture-code&client_id=oaiapp_test HTTP/1.1\r\nHost: 127.0.0.1:"+uri.getPort()+"\r\n\r\n").getBytes(StandardCharsets.US_ASCII)); while(socket.getInputStream().read()!=-1) {} } }
}
