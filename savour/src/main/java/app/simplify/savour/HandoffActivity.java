package app.simplify.savour;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import java.util.*;

/** Signature permission + explicit caller verification. Never accepts URLs, payment data or executable commands. */
public final class HandoffActivity extends Activity {
    private String requestId;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            if(!"app.still".equals(getCallingPackage())||getPackageManager().checkSignatures("app.still",getPackageName())!=PackageManager.SIGNATURE_MATCH) throw new SecurityException();
            Intent request=getIntent(); requestId=request.getStringExtra("request_id"); String prompt=request.getStringExtra("prompt");
            validate(request.getIntExtra("version",0),requestId,prompt);
            if(state==null) startActivityForResult(new Intent(this,FoodActivity.class).putExtra("request_id",requestId).putExtra("prompt",prompt),1);
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("HandoffActivity","catch_1",e); setResult(RESULT_CANCELED); finish(); }
    }
    public static void validate(int version,String id,String prompt) { if(version!=1||prompt==null||prompt.isBlank()||prompt.length()>2000) throw new IllegalArgumentException("Invalid food handoff"); UUID.fromString(id); }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data); if(request!=1) return;
        String outcome=data==null?"cancelled":data.getStringExtra("outcome");
        if(!Set.of("saved","reviewed","opened_link","cancelled").contains(outcome==null?"":outcome)) outcome="cancelled";
        setResult(RESULT_OK,new Intent().putExtra("version",1).putExtra("request_id",requestId).putExtra("outcome",outcome)); finish();
    }
}
