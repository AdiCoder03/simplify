package app.simplify.agents;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import org.json.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/** Small native MCP transport adapter. No model/account dependency, launcher or data permissions. */
public final class SimplifyClient implements AutoCloseable {
    private final Context context;private final String trustedSigner;private final Handler main=new Handler(Looper.getMainLooper());
    private final CompletableFuture<Void> connection=new CompletableFuture<>();
    private final Map<String,CompletableFuture<JSONObject>> pending=new ConcurrentHashMap<>();
    private final ScheduledExecutorService timeouts=Executors.newSingleThreadScheduledExecutor();
    private Messenger server;private boolean bound,closed;
    private final Messenger replies=new Messenger(new Handler(Looper.getMainLooper()){@Override public void handleMessage(Message message){
        Bundle data=message.getData();if(data.getInt("transport_version")!=1){failAll(new IllegalStateException("Transport version mismatch"));return;}if(data.containsKey("transport_error")){failAll(new IllegalStateException("Transport rejected the request; completion is unknown."));return;}
        try{JSONObject response=new JSONObject(data.getString("jsonrpc","{}"));String id=response.optString("id");CompletableFuture<JSONObject> future=pending.remove(id);if(future!=null)future.complete(response);}
        catch(Exception malformed){android.util.Log.e("SimplifyClient","invalid_response");failAll(new IllegalStateException("Invalid transport response"));}
    }});
    private final ServiceConnection service=new ServiceConnection(){public void onServiceConnected(ComponentName name,IBinder binder){server=new Messenger(binder);connection.complete(null);}public void onServiceDisconnected(ComponentName name){server=null;failAll(new IllegalStateException("Connection lost; completion is unknown. Retry mutations with the same request_id."));}public void onNullBinding(ComponentName name){connection.completeExceptionally(new IllegalStateException("Agent service unavailable"));}public void onBindingDied(ComponentName name){onServiceDisconnected(name);}};
    public SimplifyClient(Context context,String trustedSigner){this.context=context.getApplicationContext();this.trustedSigner=trustedSigner;}
    /** Compare with the distributor's trusted signer; do not treat merely installed code as automatically trusted. */
    public static String installedSigner(Context context)throws Exception{
        PackageInfo info=context.getPackageManager().getPackageInfo("app.still",PackageManager.GET_SIGNING_CERTIFICATES);if(info.signingInfo==null)throw new SecurityException("Signing identity unavailable");List<String> hashes=new ArrayList<>();
        for(Signature certificate:info.signingInfo.getApkContentsSigners()){StringBuilder text=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(certificate.toByteArray()))text.append(String.format(Locale.ROOT,"%02x",b&255));hashes.add(text.toString());}Collections.sort(hashes);return String.join(",",hashes);
    }
    public CompletableFuture<Void> connect(){main.post(()->{try{if(closed)throw new IllegalStateException("Client closed");if(bound)return;if(trustedSigner==null||trustedSigner.isBlank()||!trustedSigner.equals(installedSigner(context)))throw new SecurityException("Simplify signing identity mismatch");bound=context.bindService(new Intent("app.simplify.AGENT_MCP").setComponent(new ComponentName("app.still","app.still.integrations.AgentMcpService")),service,Context.BIND_AUTO_CREATE);if(!bound)throw new IllegalStateException("Simplify agent service not installed");timeouts.schedule(()->{if(!connection.isDone()){android.util.Log.e("SimplifyClient","connect_timeout");connection.completeExceptionally(new TimeoutException("Agent connection timed out"));}},15,TimeUnit.SECONDS);}catch(Exception failure){android.util.Log.e("SimplifyClient","connect_failed");connection.completeExceptionally(failure);}});return connection;}
    /** Call only after the user chooses to connect; Android supplies the true caller identity. */
    public void requestAccess(android.app.Activity owner,Collection<String> scopes,int requestCode)throws Exception{
        if(trustedSigner==null||!trustedSigner.equals(installedSigner(context)))throw new SecurityException("Simplify signing identity mismatch");
        owner.startActivityForResult(new Intent().setComponent(new ComponentName("app.still","app.still.ConnectionsActivity")).putStringArrayListExtra("requested_scopes",new ArrayList<>(scopes)),requestCode);
    }
    public CompletableFuture<JSONObject> request(String method,JSONObject params){
        CompletableFuture<JSONObject> result=new CompletableFuture<>();String id=UUID.randomUUID().toString();
        connect().whenComplete((ok,failure)->{if(failure!=null){result.completeExceptionally(failure);return;}main.post(()->{try{if(closed||server==null)throw new IllegalStateException("Client disconnected");if(pending.size()>=64)throw new IllegalStateException("Too many pending requests");pending.put(id,result);send(new JSONObject().put("jsonrpc","2.0").put("id",id).put("method",method).put("params",params));timeouts.schedule(()->{CompletableFuture<JSONObject> waiting=pending.remove(id);if(waiting!=null){android.util.Log.e("SimplifyClient","request_timeout");waiting.completeExceptionally(new TimeoutException("Completion is unknown; retry with the same tool request_id."));}},30,TimeUnit.SECONDS);}catch(Exception sendFailure){android.util.Log.e("SimplifyClient","send_failed");pending.remove(id);result.completeExceptionally(sendFailure);}});});return result;
    }
    public CompletableFuture<Void> initialized(){CompletableFuture<Void> sent=new CompletableFuture<>();main.post(()->{try{send(new JSONObject().put("jsonrpc","2.0").put("method","notifications/initialized"));sent.complete(null);}catch(Exception failure){android.util.Log.e("SimplifyClient","notification_failed");sent.completeExceptionally(failure);}});return sent;}
    private void send(JSONObject rpc)throws Exception{if(server==null)throw new IllegalStateException("Connect first");Message message=Message.obtain();Bundle data=new Bundle();data.putInt("transport_version",1);data.putString("jsonrpc",rpc.toString());message.setData(data);message.replyTo=replies;server.send(message);}
    private void failAll(Exception failure){android.util.Log.e("SimplifyClient","connection_or_transport_closed");for(var future:pending.values())future.completeExceptionally(failure);pending.clear();if(!connection.isDone())connection.completeExceptionally(failure);}
    @Override public void close(){main.post(()->{closed=true;failAll(new IllegalStateException("Client closed; in-flight completion may be unknown."));if(bound){context.unbindService(service);bound=false;}server=null;timeouts.shutdownNow();});}
}
