package app.simplify.verification;
import android.app.Service;
import android.content.*;
import android.os.*;
import app.simplify.agents.SimplifyClient;
import org.json.*;
import java.util.concurrent.*;

/** Emulator-only test client for real cross-UID calls. No product grants are created by this service. */
public final class NativeProbeService extends Service {
    private SimplifyClient client;private CompletableFuture<Void> ready;
    private final Messenger commands=new Messenger(new Handler(Looper.getMainLooper()){@Override public void handleMessage(Message request){
        try{if(request.sendingUid!=getPackageManager().getApplicationInfo("app.still",0).uid)throw new SecurityException("Only the disposable master test runner may drive this probe");Bundle data=request.getData();String id=data.getString("probe_id"),method=data.getString("method");JSONObject params=new JSONObject(data.getString("params","{}"));
            if(method.equals("probe_request_consent")){getSharedPreferences("consent_probe",0).edit().putBoolean("approved",false).commit();startActivity(new Intent(NativeProbeService.this,ConsentProbeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));reply(request.replyTo,id,new JSONObject().put("started",true),null);return;}
            if(method.equals("probe_consent_status")){reply(request.replyTo,id,new JSONObject().put("approved",getSharedPreferences("consent_probe",0).getBoolean("approved",false)),null);return;}
            Messenger returnTo=request.replyTo;ready.thenCompose(ok->client.request(method,params)).whenComplete((result,failure)->reply(returnTo,id,result,failure));
        }catch(Exception failure){reply(request.replyTo,"",null,failure);}
    }});
    @Override public void onCreate(){super.onCreate();try{
        // This disposable probe explicitly trusts the test build installed by the same test session.
        client=new SimplifyClient(this,SimplifyClient.installedSigner(this));
        JSONObject params=new JSONObject().put("protocolVersion","2025-11-25").put("clientInfo",new JSONObject().put("name","isolated-android-fixture").put("version","1")).put("capabilities",new JSONObject());
        ready=client.request("initialize",params).thenCompose(response->{if(response.has("error"))return CompletableFuture.failedFuture(new IllegalStateException("Initialize failed"));return client.initialized();});
    }catch(Exception failure){ready=CompletableFuture.failedFuture(failure);}}
    private void reply(Messenger returnTo,String id,JSONObject result,Throwable failure){if(returnTo==null)return;try{Message response=Message.obtain();Bundle data=new Bundle();data.putString("probe_id",id);if(failure==null)data.putString("result",result.toString());else data.putString("error","Probe failed");response.setData(data);returnTo.send(response);}catch(Exception unavailable){android.util.Log.e("SimplifyProbe","reply_failed");}}
    @Override public IBinder onBind(Intent intent){return commands.getBinder();}
    @Override public void onDestroy(){if(client!=null)client.close();super.onDestroy();}
}
