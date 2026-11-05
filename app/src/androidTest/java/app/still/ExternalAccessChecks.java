package app.still;
import android.app.Instrumentation;
import android.content.*;
import android.os.*;
import android.app.Activity;
import android.view.*;
import android.widget.*;
import app.still.integrations.AgentGrantStore;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

/** Disposable emulator only. Grants the separate isolated fixture app, never a real user's agent. */
final class ExternalAccessChecks {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static View find(View root,String text){if(text.contentEquals(root.getContentDescription()==null?"":root.getContentDescription())||root instanceof TextView&&text.equals(((TextView)root).getText().toString()))return root;if(root instanceof ViewGroup){ViewGroup group=(ViewGroup)root;for(int i=0;i<group.getChildCount();i++){View result=find(group.getChildAt(i),text);if(result!=null)return result;}}return null;}
    private static final class Probe implements AutoCloseable {
        final Context context;final CompletableFuture<Messenger> server=new CompletableFuture<>();final Map<String,CompletableFuture<JSONObject>> pending=new ConcurrentHashMap<>();boolean bound;
        final Messenger replies=new Messenger(new Handler(Looper.getMainLooper()){@Override public void handleMessage(Message message){Bundle data=message.getData();CompletableFuture<JSONObject> request=pending.remove(data.getString("probe_id"));if(request!=null)try{if(data.containsKey("error"))throw new IllegalStateException(data.getString("error"));request.complete(new JSONObject(data.getString("result")));}catch(Exception failure){request.completeExceptionally(failure);}}});
        final ServiceConnection connection=new ServiceConnection(){public void onServiceConnected(ComponentName name,IBinder binder){server.complete(new Messenger(binder));}public void onServiceDisconnected(ComponentName name){server.completeExceptionally(new IllegalStateException("Probe disconnected"));}};
        Probe(Context context){this.context=context;bound=context.bindService(new Intent().setComponent(new ComponentName("app.simplify.verification","app.simplify.verification.NativeProbeService")),connection,Context.BIND_AUTO_CREATE|(Build.VERSION.SDK_INT>=34?Context.BIND_ALLOW_ACTIVITY_STARTS:0));check(bound,"Isolated client APK installed");}
        JSONObject request(String method,JSONObject params)throws Exception{String id=UUID.randomUUID().toString();CompletableFuture<JSONObject> response=new CompletableFuture<>();pending.put(id,response);Message message=Message.obtain();Bundle data=new Bundle();data.putString("probe_id",id);data.putString("method",method);data.putString("params",params.toString());message.setData(data);message.replyTo=replies;server.get(10,TimeUnit.SECONDS).send(message);try{return response.get(35,TimeUnit.SECONDS);}finally{pending.remove(id);}}
        JSONObject call(String name,JSONObject args)throws Exception{return request("tools/call",new JSONObject().put("name",name).put("arguments",args));}
        public void close(){if(bound){context.unbindService(connection);bound=false;}}
    }
    /** Physical-device route: no document/check-in rewrites, no clearing, only exact UUID fixture cleanup. */
    static List<String> runPhoneSafe(Instrumentation runner)throws Exception{
        Context context=runner.getTargetContext(); String pkg="app.simplify.verification",title="TEST · phone MCP "+UUID.randomUUID();
        var preferences=context.getSharedPreferences("external_agent_grants",0); JSONObject oldRoot=new JSONObject(preferences.getString("grants","{}")); Object previous=oldRoot.opt(pkg);
        AgentGrantStore grants=new AgentGrantStore(context); List<String> passed=new ArrayList<>();
        try(Probe probe=new Probe(context)){
            grants.revoke(pkg);
            check(probe.request("tools/list",new JSONObject()).getJSONObject("result").getJSONArray("tools").length()==1,"Unapproved client only discovers");
            check(probe.call("discover_addons",new JSONObject()).getJSONObject("result").getJSONObject("structuredContent").getJSONArray("addons").length()>=12,"Native discovery works");
            passed.add("S24 cross-UID discovery is default-deny");
            Activity host=runner.startActivitySync(new Intent(context,ConnectionsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));runner.waitForIdleSync();var monitor=runner.addMonitor(ConnectionsActivity.class.getName(),null,false);Activity consent=null;
            try{
                probe.request("probe_request_consent",new JSONObject());consent=runner.waitForMonitorWithTimeout(monitor,7000);check(consent!=null&&pkg.equals(consent.getCallingPackage()),"Actual Android caller identity");Activity approval=consent;runner.waitForIdleSync();
                runner.runOnMainSync(()->{View root=approval.getWindow().getDecorView();check(find(root,"Approve reminders:read")!=null&&find(root,"Approve reminders:write")==null,"Only requested scope");find(root,"Allow access").performClick();});
                check(grants.principal(context.getPackageManager().getApplicationInfo(pkg,0).uid,"reminders:read")!=null,"Read grant committed");
                check(probe.call("create_task",new JSONObject()).has("error"),"Write remains denied");
            }finally{runner.removeMonitor(monitor);if(consent!=null){Activity a=consent;runner.runOnMainSync(a::finish);}runner.runOnMainSync(host::finish);}
            passed.add("S24 production consent verifies caller and narrows scopes");
            grants.grant(pkg,Set.of("reminders:read","reminders:write"),System.currentTimeMillis()+60000);
            JSONObject create=new JSONObject().put("title",title).put("due_at","").put("repeat","none").put("request_id",UUID.randomUUID().toString()).put("user_text","Save this reminder: "+title);
            check(!probe.call("create_task",create).getJSONObject("result").getBoolean("isError"),"Create committed");check(!probe.call("create_task",create).getJSONObject("result").getBoolean("isError"),"Retry committed");
            check(new TaskStore(context).all().stream().filter(t->t.title.equals(title)).count()==1,"Single canonical fixture");
            JSONObject read=new JSONObject().put("filter","open").put("request_id",UUID.randomUUID().toString()).put("user_text","");check(probe.call("list_tasks",read).toString().contains(title),"Canonical read");
            passed.add("S24 main-app task create/read/retry uses one canonical fixture");
            grants.revoke(pkg);check(probe.call("list_tasks",read).has("error"),"Live revocation");grants.grant(pkg,Set.of("diagnostics:read"),System.currentTimeMillis()+60000);
            JSONObject diagnostics=probe.call("get_diagnostics",new JSONObject());check(diagnostics.getJSONObject("result").getJSONObject("structuredContent").has("events")&&!diagnostics.toString().contains(title),"Redacted scoped diagnostics");
            passed.add("S24 revocation and separate diagnostics scope work across app UIDs");
            JSONObject query=new JSONObject().put("query","Find public places").put("location","").put("at","").put("needs_location",true).put("request_id",UUID.randomUUID().toString()).put("user_text","Search for places near me");
            grants.grant(pkg,Set.of("web:search"),System.currentTimeMillis()+60000);JSONObject noModel=probe.call("web_search",query);check(noModel.has("error")||noModel.getJSONObject("result").getBoolean("isError"),"Web scope alone cannot spend model usage");
            grants.grant(pkg,Set.of("web:search","models:invoke"),System.currentTimeMillis()+60000);JSONObject noLocation=probe.call("web_search",query);check(noLocation.has("error")||noLocation.getJSONObject("result").getBoolean("isError"),"Web/model scope cannot read private location without separate access");
            passed.add("External web search requires model access and separate personal-location scope without invoking a real lookup");
        }finally{
            runner.runOnMainSync(()->{for(Task t:new TaskStore(context).all())if(t.title.equals(title)){AlarmEngine.cancel(context,t.id);new TaskStore(context).delete(t.id);}});
            JSONObject current=new JSONObject(preferences.getString("grants","{}"));if(previous==null)current.remove(pkg);else current.put(pkg,previous);check(preferences.edit().putString("grants",current.toString()).commit(),"Fixture grant restored");
            check(new TaskStore(context).all().stream().noneMatch(t->t.title.equals(title)),"Fixture task removed");
        }
        passed.add("S24 fixture task and temporary client grant cleaned up");return passed;
    }
    static List<String> run(Instrumentation runner)throws Exception{
        Context context=runner.getTargetContext();String pkg="app.simplify.verification",title="TEST · external MCP "+UUID.randomUUID();
        var preferences=context.getSharedPreferences("external_agent_grants",0);String before=preferences.getString("grants",null);var coachPrefs=context.getSharedPreferences("coach_profile",0);String coachBefore=coachPrefs.getString("state",null);var lifePrefs=context.getSharedPreferences("life_journal",0);String lifeBefore=lifePrefs.getString("state",null);List<String> passed=new ArrayList<>();AgentGrantStore grants=new AgentGrantStore(context);
        try(Probe probe=new Probe(context)){
            grants.revoke(pkg);
            JSONArray initial=probe.request("tools/list",new JSONObject()).getJSONObject("result").getJSONArray("tools");check(initial.length()==1&&initial.getJSONObject(0).getString("name").equals("discover_addons"),"Unapproved client sees only discovery");
            check(probe.call("discover_addons",new JSONObject()).getJSONObject("result").getJSONObject("structuredContent").getJSONArray("addons").length()>=12,"Real cross-UID add-on discovery");
            check(probe.call("get_diagnostics",new JSONObject()).has("error"),"Diagnostics denied without its scope");
            passed.add("Real external Android client discovers MCP add-ons without personal-data access");

            grants.grant(pkg,Set.of("reminders:read","reminders:write"),System.currentTimeMillis()+60000);
            String id=UUID.randomUUID().toString();JSONObject create=new JSONObject().put("title",title).put("due_at","").put("repeat","none").put("request_id",id).put("user_text","Save this reminder: "+title);
            JSONObject first=probe.call("create_task",create),second=probe.call("create_task",create);check(!first.getJSONObject("result").getBoolean("isError")&&!second.getJSONObject("result").getBoolean("isError"),"Headless task calls returned committed receipts");
            long count=new TaskStore(context).all().stream().filter(task->task.title.equals(title)).count();check(count==1,"Cross-app retry created only one canonical task");
            JSONObject read=new JSONObject().put("filter","open").put("request_id",UUID.randomUUID().toString()).put("user_text","");check(probe.call("list_tasks",read).toString().contains(title),"Preferred client reads canonical task state");
            passed.add("External MCP tools create/read through canonical validators with retry-safe receipts and no chat UI");

            grants.revoke(pkg);check(probe.call("list_tasks",read).has("error"),"Revocation applies to already connected client");
            grants.grant(pkg,Set.of("diagnostics:read"),System.currentTimeMillis()+60000);JSONObject diagnostics=probe.call("get_diagnostics",new JSONObject());check(diagnostics.getJSONObject("result").getJSONObject("structuredContent").has("events")&&!diagnostics.toString().contains(title),"Scoped diagnostics return metadata without task content");
            passed.add("Live external-agent revocation and separately scoped redacted diagnostics");

            grants.grant(pkg,Set.of("documents:read","documents:write"),System.currentTimeMillis()+60000);
            JSONObject docArgs=new JSONObject().put("document","goals").put("request_id",UUID.randomUUID().toString()).put("user_text","");
            JSONObject document=probe.call("read_agent_document",docArgs).getJSONObject("result").getJSONObject("structuredContent");String original=document.getString("text"),editId=UUID.randomUUID().toString();
            JSONObject edit=new JSONObject().put("document","goals").put("instruction","Use a short goal").put("content","TEST · a quiet, manageable next step.").put("document_revision","stale").put("request_id",editId).put("user_text","Use a short goal");
            check(probe.call("edit_agent_document",edit).getJSONObject("result").getBoolean("isError")&&new app.still.coach.CoachStore(context).document("goals").equals(original),"Stale external document rewrite rejected");
            edit.put("document_revision",document.getString("document_revision"));JSONObject edited=probe.call("edit_agent_document",edit);check(!edited.getJSONObject("result").getBoolean("isError"),"Current revision edit succeeds");
            int versions=new app.still.coach.CoachStore(context).read().getJSONArray("revisions").length();check(!probe.call("edit_agent_document",edit).getJSONObject("result").getBoolean("isError")&&new app.still.coach.CoachStore(context).read().getJSONArray("revisions").length()==versions,"Retry returns receipt before stale check, without another revision");
            passed.add("External document edits enforce revisions and return the original receipt on retry");

            new app.still.life.LifeStore(context).change(UUID.randomUUID().toString(),state->{state.getJSONObject("config").put("profile_learning",false);return "fixture";});
            grants.grant(pkg,Set.of("routines:write"),System.currentTimeMillis()+60000);JSONObject enableLearning=new JSONObject().put("key","profile_learning").put("value","true").put("request_id",UUID.randomUUID().toString()).put("user_text","Enable automatic profile learning");
            check(probe.call("set_life_preference",enableLearning).getJSONObject("result").getBoolean("isError")&&!new app.still.life.LifeStore(context).config().getBoolean("profile_learning"),"Routine scope cannot enable online data sharing");
            passed.add("Routine access alone cannot enable online profile learning");

            grants.revoke(pkg);Activity host=runner.startActivitySync(new Intent(context,ConnectionsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));runner.waitForIdleSync();var monitor=runner.addMonitor(ConnectionsActivity.class.getName(),null,false);Activity consent=null;
            try{
                probe.request("probe_request_consent",new JSONObject());consent=runner.waitForMonitorWithTimeout(monitor,7000);check(consent!=null&&pkg.equals(consent.getCallingPackage()),"Android reports the actual external calling package");Activity approval=consent;runner.waitForIdleSync();
                runner.runOnMainSync(()->{View root=approval.getWindow().getDecorView();check(find(root,"Approve reminders:read")!=null&&find(root,"Approve reminders:write")==null,"Only actual requested access is presented");find(root,"Allow access").performClick();});
                check(grants.principal(context.getPackageManager().getApplicationInfo(pkg,0).uid,"reminders:read")!=null&&grants.principal(context.getPackageManager().getApplicationInfo(pkg,0).uid,"reminders:write")==null,"User approval pins only selected external scope");
                long deadline=SystemClock.uptimeMillis()+4000;boolean returned=false;while(SystemClock.uptimeMillis()<deadline){if(probe.request("probe_consent_status",new JSONObject()).getBoolean("approved")){returned=true;break;}SystemClock.sleep(50);}check(returned,"Approval result returns to preferred agent");
            }finally{runner.removeMonitor(monitor);if(consent!=null){Activity activity=consent;runner.runOnMainSync(activity::finish);}runner.runOnMainSync(host::finish);}
            passed.add("Real cross-UID consent verifies Android caller identity and returns approved scopes to the agent");

            grants.grant(pkg,Set.of("profile:read","checkins:read","checkins:write","reviews:read"),System.currentTimeMillis()+60000);
            new app.still.life.LifeStore(context).change(UUID.randomUUID().toString(),state->{state.getJSONObject("facts").put("test_external_fact",new JSONObject().put("value","TEST reported interest").put("source","TEST exact quote"));return "fixture";});
            JSONObject profile=probe.call("read_profile",new JSONObject().put("cursor","").put("limit",40).put("request_id",UUID.randomUUID().toString()).put("user_text","")).getJSONObject("result").getJSONObject("structuredContent").getJSONObject("data");check(profile.getJSONObject("facts").has("test_external_fact"),"External profile read returns canonical sourced facts");
            String account="TEST · a quiet evening helped me rest.";JSONObject saveNote=new JSONObject().put("date",java.time.LocalDate.now().toString()).put("kind","night").put("text",account).put("request_id",UUID.randomUUID().toString()).put("user_text","Save my check-in: "+account);
            check(!probe.call("save_checkin",saveNote).getJSONObject("result").getBoolean("isError"),"Natural check-in saved without foreground UI or another model");
            JSONObject notes=probe.call("read_checkins",new JSONObject().put("days",1).put("cursor","").put("limit",8).put("request_id",UUID.randomUUID().toString()).put("user_text","")).getJSONObject("result").getJSONObject("structuredContent").getJSONObject("data");check(notes.toString().contains(account),"External check-in read returns original account");
            JSONObject audit=probe.call("read_life_audit",new JSONObject().put("scope","week").put("request_id",UUID.randomUUID().toString()).put("user_text","")).getJSONObject("result").getJSONObject("structuredContent").getJSONObject("data");check(!audit.getBoolean("health_connect_included")&&audit.getBoolean("missing_records_are_not_inactivity"),"Direct weekly audit preserves uncertainty");
            passed.add("Preferred agent reads profile/check-ins, saves a natural account and obtains the weekly audit headlessly");
        }finally{
            runner.runOnMainSync(()->{for(Task task:new TaskStore(context).all())if(task.title.equals(title)){AlarmEngine.cancel(context,task.id);new TaskStore(context).delete(task.id);}});
            if(before==null)preferences.edit().remove("grants").commit();else preferences.edit().putString("grants",before).commit();
            if(coachBefore==null)coachPrefs.edit().remove("state").commit();else coachPrefs.edit().putString("state",coachBefore).commit();
            if(lifeBefore==null)lifePrefs.edit().remove("state").commit();else lifePrefs.edit().putString("state",lifeBefore).commit();
            new app.still.life.LifeStore(context).document();app.still.life.RoutineReceiver.restore(context);
        }
        return passed;
    }
}
