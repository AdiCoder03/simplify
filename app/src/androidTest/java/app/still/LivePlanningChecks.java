package app.still;
import android.app.*;import android.content.*;import app.still.agent.*;import app.still.auth.*;import app.still.life.*;import org.json.*;import java.time.*;import java.util.*;
/** Opt-in live inference: synthetic context only; no coordinator, personal store or OS alarm execution. */
final class LivePlanningChecks {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static List<String> run(Instrumentation runner)throws Exception{
  Context c=runner.getTargetContext();ChatGptAccount saved=ChatGptAccount.get(c);if(!saved.connected())throw new IllegalStateException("live_connection_required");
  AccountSession account=new AccountSession(){String model=saved.selectedModel();public String accessToken()throws Exception{return saved.accessToken();}public String selectedModel(){return model;}public void selectModel(String value){model=value;}};
  ChatGptProvider provider=new ChatGptProvider(account,HttpsTransport.system());ZonedDateTime now=ZonedDateTime.now();List<String> passed=new ArrayList<>();
  AgentChecks.MemoryRepository repo=new AgentChecks.MemoryRepository();repo.defaults.put("reminder_time","09:00");repo.defaults.put("snooze_minutes","10");String title="TEST synthetic live reminder "+UUID.randomUUID();
  PlanningContext context=new PlanningContext("Save an unscheduled inbox task with exactly this title: "+title+". No date, no alarm, no other actions.",repo.load(),now,new JSONArray());
  AgentPlan plan=provider.plan(context);check(plan.actions.size()==1&&plan.actions.get(0).tool.equals("create_task"),"Expected exactly one create task");JSONObject args=plan.actions.get(0).args;check(args.getString("title").equals(title)&&args.getString("due_at").isEmpty()&&args.getString("repeat").equals("none"),"Expected exact synthetic task and no alarm");
  ActionExecutor executor=new ActionExecutor(repo,new AgentChecks.Scheduler(),ActionRegistry.standard());String id=UUID.randomUUID().toString();executor.execute(id,context.revision,plan,now);executor.execute(id,context.revision,plan,now);check(repo.tasks.size()==1&&repo.tasks.get(0).title.equals(title),"Live planned task validates/executes once in isolated repository");passed.add("Live structured reminder plan validates and executes idempotently in an isolated repository");
  PlanningContext pizza=new PlanningContext("Suggest pizza styles without searching online",new AgentChecks.MemoryRepository().load(),now,new JSONArray());AgentPlan suggestions=provider.plan(pizza);check(suggestions.actions.isEmpty()&&!suggestions.answer.isBlank(),"Pizza options must be a conversational answer, not a companion action");passed.add("Live pizza-options request stays in conversation without companion navigation");
  String name="verification_live_"+UUID.randomUUID();try{
   String note="I read a chapter and took a gentle walk. I felt settled afterward.";String source="Save my night check-in for "+now.toLocalDate()+". Preserve this exact note: "+note+" Do not create separate activity, social or mood records.";
   PlanningContext checkin=new PlanningContext(source,new AgentChecks.MemoryRepository().load(),now,new JSONArray());AgentPlan notePlan=provider.plan(checkin);check(notePlan.actions.size()==1&&notePlan.actions.get(0).tool.equals("save_checkin"),"Expected exactly one natural check-in save");var action=notePlan.actions.get(0);check(action.args.getString("text").equals(note)&&action.args.getString("kind").equals("night")&&action.args.getString("date").equals(now.toLocalDate().toString()),"Check-in quote/date preserved");
   LifeStore store=new LifeStore(c,name);String request=UUID.randomUUID().toString();LifeDataTools.execute(store,request,source,action.tool,action.args,now);LifeDataTools.execute(store,request,source,action.tool,action.args,now);JSONObject state=store.read();check(state.getJSONArray("checkins").length()==1&&state.getJSONArray("activities").length()==0&&state.getJSONArray("moods").length()==0,"Check-in saved once without invented structured data");passed.add("Live structured check-in plan preserves the exact account and saves once in isolated storage");
  }finally{check(c.deleteSharedPreferences(name),"Synthetic check-in fixture cleanup failed");}
  return passed;
 }
}
