package app.simplify.bridge;
import android.app.Service;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import org.json.*;
import java.util.*;
/** Signature-protected, bounded data protocol. UI stays in Simplify; each companion owns its canonical records. */
public abstract class DataService extends Service{
 private final HandlerThread thread=new HandlerThread("companion-data");private Messenger messenger;
 @Override public void onCreate(){super.onCreate();thread.start();messenger=new Messenger(new Handler(thread.getLooper()){public void handleMessage(Message m){try{String[] packages=getPackageManager().getPackagesForUid(m.sendingUid);if(packages==null||!Arrays.asList(packages).contains("app.still")||getPackageManager().checkSignatures("app.still",getPackageName())!=PackageManager.SIGNATURE_MATCH)throw new SecurityException("Untrusted companion caller");Bundle data=m.getData();String id=data.getString("id"),command=data.getString("command"),raw=data.getString("payload","{}");UUID.fromString(id);if(data.getInt("version")!=1||raw.length()>64000)throw new IllegalArgumentException("Invalid data request");JSONObject result=execute(id,command,new JSONObject(raw));reply(m,id,result,null);}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("DataService","catch_1",e);reply(m,m.getData().getString("id",""),null,e instanceof SecurityException?"Caller not allowed":e.getMessage());}}});}
 private void reply(Message request,String id,JSONObject result,String error){if(request.replyTo==null)return;try{String body=result==null?"{}":result.toString();if(body.length()>400000)throw new IllegalStateException("Companion result too large");Message response=Message.obtain();Bundle b=new Bundle();b.putInt("version",1);b.putString("id",id);b.putString("result",body);b.putString("error",error);response.setData(b);request.replyTo.send(response);}catch(Exception ignored){app.simplify.diagnostics.FailureLog.capture("DataService","catch_2",ignored);}}
 protected abstract JSONObject execute(String id,String command,JSONObject payload)throws Exception;
 @Override public IBinder onBind(Intent intent){return messenger.getBinder();}
 @Override public void onDestroy(){thread.quitSafely();super.onDestroy();}
}
