package app.simplify.verification;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import app.simplify.agents.SimplifyClient;
import java.util.*;
/** Emulator cross-UID consent fixture; no access is granted without the real approval screen. */
public final class ConsentProbeActivity extends Activity {
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null)return;try{SimplifyClient client=new SimplifyClient(this,SimplifyClient.installedSigner(this));client.requestAccess(this,List.of("reminders:read"),91);client.close();}catch(Exception failure){android.util.Log.e("SimplifyProbe","consent_start_failed");finish();}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==91){getSharedPreferences("consent_probe",0).edit().putBoolean("approved",result==RESULT_OK&&data!=null&&data.getStringArrayListExtra("approved_scopes")!=null&&data.getStringArrayListExtra("approved_scopes").contains("reminders:read")).apply();finish();}}
}
