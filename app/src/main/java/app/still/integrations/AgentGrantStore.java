package app.still.integrations;
import android.content.*;
import android.content.pm.*;
import org.json.*;
import java.security.MessageDigest;
import java.util.*;

/** Private grants are writable only inside Simplify. No exported grant/enable operation exists. */
public final class AgentGrantStore {
    private final Context context;private final SharedPreferences prefs;private static final Object LOCK=new Object();
    public AgentGrantStore(Context context){this.context=context.getApplicationContext();prefs=context.getSharedPreferences("external_agent_grants",0);}
    public String signer(String pkg)throws Exception{
        PackageInfo info=context.getPackageManager().getPackageInfo(pkg,PackageManager.GET_SIGNING_CERTIFICATES);List<String> hashes=new ArrayList<>();
        if(info.signingInfo==null)throw new SecurityException("No signing identity");
        for(Signature signature:info.signingInfo.getApkContentsSigners()){byte[] hash=MessageDigest.getInstance("SHA-256").digest(signature.toByteArray());StringBuilder text=new StringBuilder();for(byte b:hash)text.append(String.format(Locale.ROOT,"%02x",b&255));hashes.add(text.toString());}Collections.sort(hashes);return String.join(",",hashes);
    }
    private JSONObject read()throws JSONException{return new JSONObject(prefs.getString("grants","{}"));}
    /** Called by a future user-approved connection screen, never by the external protocol. */
    public String grant(String pkg,Set<String> scopes,long expires)throws Exception{
        return grant(pkg,scopes,expires,signer(pkg));
    }
    public String grant(String pkg,Set<String> scopes,long expires,String displayedSigner)throws Exception{
        if(expires<=System.currentTimeMillis()||expires>System.currentTimeMillis()+366L*86400000||!CapabilityCatalog.scopes().containsAll(scopes))throw new IllegalArgumentException("Invalid grant scope or expiry");
        int uid=context.getPackageManager().getApplicationInfo(pkg,0).uid;String cert=signer(pkg);if(!cert.equals(displayedSigner))throw new SecurityException("App identity changed during approval");String[] siblings=context.getPackageManager().getPackagesForUid(uid);if(siblings==null||siblings.length!=1)throw new SecurityException("Shared-UID clients are not supported");
        synchronized(LOCK){JSONObject root=read(),old=root.optJSONObject(pkg);String id=old!=null&&old.optInt("uid")==uid&&old.optString("signer").equals(cert)?old.getString("client_id"):UUID.randomUUID().toString();
            if(root.length()>=100&&!root.has(pkg))throw new IllegalStateException("Connection limit reached");root.put(pkg,new JSONObject().put("client_id",id).put("uid",uid).put("signer",cert).put("scopes",new JSONArray(new TreeSet<>(scopes))).put("approved_at",System.currentTimeMillis()).put("expires",expires).put("revoked",false));save(root);return id;}
    }
    public JSONObject connections()throws JSONException{synchronized(LOCK){return read();}}
    public void revoke(String pkg)throws JSONException{synchronized(LOCK){JSONObject root=read(),grant=root.optJSONObject(pkg);if(grant!=null){grant.put("revoked",true);save(root);}}}
    private void save(JSONObject root){if(!prefs.edit().putString("grants",root.toString()).commit())throw new IllegalStateException("Could not save agent permissions");}
    public String principal(int uid,String scope){
        try{synchronized(LOCK){String[] packages=context.getPackageManager().getPackagesForUid(uid);if(packages==null||packages.length!=1)return null;String pkg=packages[0];JSONObject grant=read().optJSONObject(pkg);
            if(grant==null||grant.optBoolean("revoked")||grant.optLong("expires")<=System.currentTimeMillis()||grant.optInt("uid")!=uid||!grant.getString("signer").equals(signer(pkg)))return null;
            JSONArray scopes=grant.getJSONArray("scopes");for(int i=0;i<scopes.length();i++)if(scopes.getString(i).equals(scope))return grant.getString("client_id");return null;}}
        catch(Exception failure){app.simplify.diagnostics.FailureLog.capture("agents","authorization",failure);return null;}
    }
}
