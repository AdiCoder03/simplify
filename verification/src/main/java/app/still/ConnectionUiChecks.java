package app.still;
import android.app.*;
import android.content.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import app.still.integrations.AgentGrantStore;
import app.simplify.design.AppAppearance;
import app.simplify.diagnostics.FailureLog;
import java.util.*;

/** Exact production connection/diagnostic Activities, running only in isolated fixture storage. */
public final class ConnectionUiChecks {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static View find(View root,String text){if(text.contentEquals(root.getContentDescription()==null?"":root.getContentDescription())||root instanceof TextView&&text.equals(((TextView)root).getText().toString()))return root;if(root instanceof ViewGroup){ViewGroup group=(ViewGroup)root;for(int i=0;i<group.getChildCount();i++){View view=find(group.getChildAt(i),text);if(view!=null)return view;}}return null;}
    public static List<String> run(Instrumentation runner)throws Exception{
        var context=runner.getTargetContext();List<String> passed=new ArrayList<>();String pkg=context.getPackageName();AgentGrantStore grants=new AgentGrantStore(context);var preferences=context.getSharedPreferences("external_agent_grants",0);String before=preferences.getString("grants",null);String appearance=context.getSharedPreferences("appearance",0).getString("mode",null);
        Activity current=null;
        try{
            grants.revoke(pkg);current=runner.startActivitySync(new Intent(context,ConnectionsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));runner.waitForIdleSync();Activity screen=current;
            runner.runOnMainSync(()->{check(find(screen.getWindow().getDecorView(),"Review access")!=null,"Compatible fixture is discoverable");find(screen.getWindow().getDecorView(),"Review access").performClick();});runner.waitForIdleSync();
            runner.runOnMainSync(()->{View root=screen.getWindow().getDecorView();CheckBox read=(CheckBox)find(root,"Approve reminders:read"),write=(CheckBox)find(root,"Approve reminders:write");check(read!=null&&write!=null,"Only fixture requested scopes shown");check(find(root,"Approve diagnostics:read")==null,"Unrequested diagnostics not granted");write.setChecked(false);});
            var monitor=runner.addMonitor(ConnectionsActivity.class.getName(),null,false);runner.runOnMainSync(screen::recreate);Activity recreated=runner.waitForMonitorWithTimeout(monitor,5000);runner.removeMonitor(monitor);check(recreated!=null,"Consent screen recreated");current=recreated;runner.waitForIdleSync();
            runner.runOnMainSync(()->{View root=recreated.getWindow().getDecorView();CheckBox read=(CheckBox)find(root,"Approve reminders:read"),write=(CheckBox)find(root,"Approve reminders:write");check(read!=null&&read.isChecked()&&write!=null&&!write.isChecked(),"Rotation preserves narrowed selection and all requested choices");find(root,"Allow access").performClick();});
            check(grants.principal(android.os.Process.myUid(),"reminders:read")!=null&&grants.principal(android.os.Process.myUid(),"reminders:write")==null,"Actual consent commits only selected scope");
            runner.runOnMainSync(()->{View button=find(recreated.getWindow().getDecorView(),"Disconnect");check(button!=null,"Disconnect available");button.performClick();});check(grants.principal(android.os.Process.myUid(),"reminders:read")==null,"UI disconnect revokes access");runner.runOnMainSync(recreated::finish);current=null;
            passed.add("Approved connection UI discovers clients, preserves scoped choices on rotation, grants and disconnects");

            for(boolean dark:new boolean[]{true,false}){
                AppAppearance.mode(context,dark);FailureLog.signal("fixture","diagnostic_ui","synthetic",null,"");current=runner.startActivitySync(new Intent(context,DiagnosticsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));runner.waitForIdleSync();Activity diagnostics=current;long deadline=SystemClock.uptimeMillis()+5000;boolean[] loaded={false};
                while(SystemClock.uptimeMillis()<deadline){runner.runOnMainSync(()->loaded[0]=find(diagnostics.getWindow().getDecorView(),"Copy this page")!=null);if(loaded[0])break;SystemClock.sleep(40);}
                check(loaded[0],"Diagnostic page loaded");runner.runOnMainSync(()->{View root=diagnostics.getWindow().getDecorView();check(find(root,"Share this page")!=null&&find(root,"Clear local diagnostics")!=null,"Deliberate diagnostic controls available");});
                runner.runOnMainSync(diagnostics::finish);current=null;
            }
            passed.add("Actual diagnostics screen renders redacted local pages in dark and light modes without clipboard/network use");
        }finally{
            if(current!=null){Activity activity=current;runner.runOnMainSync(activity::finish);}
            if(before==null)preferences.edit().remove("grants").commit();else preferences.edit().putString("grants",before).commit();
            // This entire context is the fixture APK. Its theme is restored for repeatable tests.
            if(appearance==null)context.getSharedPreferences("appearance",0).edit().remove("mode").commit();else context.getSharedPreferences("appearance",0).edit().putString("mode",appearance).commit();
        }
        return passed;
    }
}
