package app.still;
import android.app.*;import android.content.*;import android.os.*;import java.util.*;
/** Instrumentation-only fresh tasks: never clear/reuse the owner's task, and bound creation waits. */
final class TestActivities {
 static Activity open(Instrumentation r,Class<? extends Activity> type)throws Exception{
  Intent intent=new Intent(r.getTargetContext(),type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_NEW_DOCUMENT);
  return open(r,intent);
 }
 static Activity open(Instrumentation r,Intent source)throws Exception{
  // A standard MainActivity root makes an owned test task; launch singleTop Assistant above it.
  Activity host=launch(r,new Intent(r.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_NEW_DOCUMENT),null);
  try{return launch(r,new Intent(source).setFlags(0),host);}catch(Throwable failure){close(r,host);throw failure;}
 }
 private static Activity launch(Instrumentation r,Intent intent,Activity host)throws Exception{
  String action="app.still.test.launch."+UUID.randomUUID();intent.setAction(action);intent.setData(android.net.Uri.parse("simplify-test://launch/"+UUID.randomUUID()));var monitor=r.addMonitor(filter(action),null,false);
  try{if(host==null)r.getTargetContext().startActivity(intent);else r.runOnMainSync(()->host.startActivity(intent));Activity a=r.waitForMonitorWithTimeout(monitor,10000);if(a==null){app.simplify.diagnostics.FailureLog.signal("verification","activity_launch","timeout",null,"");throw new AssertionError("Test Activity did not start within 10 seconds");}return a;}finally{r.removeMonitor(monitor);}
 }
 private static IntentFilter filter(String action){IntentFilter f=new IntentFilter(action);f.addDataScheme("simplify-test");return f;}
 static void close(Instrumentation r,Activity a){if(a!=null)r.runOnMainSync(a::finishAndRemoveTask);}
 static List<String> regression(Instrumentation r)throws Exception{
  Activity first=null,second=null;try{
   first=open(r,AssistantActivity.class);r.waitForIdleSync();Activity original=first;r.runOnMainSync(()->{((android.widget.EditText)ComposerChecks.find(original.getWindow().getDecorView(),"Request for Simplify")).setText("TEST unsent launch draft");});
   second=open(r,AssistantActivity.class);r.waitForIdleSync();if(first==second||first.getTaskId()==second.getTaskId())throw new AssertionError("Test launch reused existing singleTop screen: sameInstance="+(first==second)+", sameTask="+(first.getTaskId()==second.getTaskId()));
   r.runOnMainSync(()->{if(!((android.widget.EditText)ComposerChecks.find(original.getWindow().getDecorView(),"Request for Simplify")).getText().toString().equals("TEST unsent launch draft"))throw new AssertionError("Pre-existing draft was altered");});
   return List.of("Bounded fresh-task launch completes with an assistant already open and preserves its unsent draft");
  }finally{close(r,second);close(r,first);}
 }
}
