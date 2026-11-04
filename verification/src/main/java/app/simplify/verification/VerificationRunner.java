package app.simplify.verification;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import android.os.PowerManager;
import app.still.auth.*;
import app.still.agent.*;
import app.still.local.LocalModel;
import app.still.life.MorningCheckIn;
import app.still.life.LifeStore;
import app.still.life.ReflectionStore;
import app.still.life.NightCheckIn;
import app.still.coach.CarePolicy;
import app.still.coach.CoachActions;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

/** Synthetic-only checks compiled against the exact production sources. No personal stores or real account access. */
public final class VerificationRunner extends Instrumentation {
    private int passed;
    private interface Test { void run() throws Exception; }
    private static void check(boolean value,String label) { if(!value)throw new AssertionError(label); }
    private void test(String name,Test action)throws Exception {
        action.run();passed++;Bundle result=new Bundle();result.putString("stream","PASS: "+name+"\n");sendStatus(0,result);
    }
    private static void reject(Test action)throws Exception {
        boolean rejected=false;try{action.run();}catch(Exception expected){rejected=true;}check(rejected,"Unsafe/incomplete response must be rejected");
    }
    private static InputStream bytes(String text){return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));}
    private static String event(JSONObject data){return "data: "+data+"\n\n";}
    private static String delta(int output,int content,String text)throws Exception{return event(new JSONObject().put("type","response.output_text.delta").put("output_index",output).put("content_index",content).put("delta",text));}
    private static String terminal(JSONArray output)throws Exception{return event(new JSONObject().put("type","response.completed").put("response",new JSONObject().put("status","completed").put("output",output)));}
    private static JSONObject message(String text)throws Exception{return new JSONObject().put("type","message").put("content",new JSONArray().put(new JSONObject().put("type","output_text").put("text",text)));}
    private static String plan()throws Exception{return new JSONObject().put("version",1).put("actions",new JSONArray().put(new JSONObject().put("tool","list_tasks").put("args",new JSONObject().put("filter","open")))).put("answer","").put("assumptions",new JSONArray()).toString();}
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){app.simplify.diagnostics.FailureLog.install(getTargetContext());Bundle result=new Bundle();int code=Activity.RESULT_OK;
        try{
            test("Delta-only structured completion",()->{String text=plan();String stream=delta(0,0,text.substring(0,20))+delta(0,0,text.substring(20))+terminal(new JSONArray());check(AgentPlan.parse(ResponseStream.read(bytes(stream))).actions.get(0).tool.equals("list_tasks"),"Completed delta plan");});
            test("Terminal output wins without duplicated deltas",()->check(ResponseStream.read(bytes(delta(0,0,"wrong partial")+terminal(new JSONArray().put(message("complete"))))).equals("complete"),"Use terminal text once"));
            test("Done event replaces accumulated deltas",()->{String done=event(new JSONObject().put("type","response.output_text.done").put("output_index",0).put("content_index",0).put("text","finished"));check(ResponseStream.read(bytes(delta(0,0,"unfinished")+done+terminal(new JSONArray()))).equals("finished"),"Done is authoritative");});
            test("Interleaved indexes restore numeric output order",()->check(ResponseStream.read(bytes(delta(10,0,"C")+delta(2,1,"B")+delta(2,0,"A")+terminal(new JSONArray()))).equals("ABC"),"Numeric ordering"));
            test("Partly populated terminal retains missing streamed content",()->check(ResponseStream.read(bytes(delta(0,0,"A")+delta(0,1,"B")+terminal(new JSONArray().put(message("A"))))).equals("AB"),"Merge per content index, never drop a second part"));
            test("Invalid indexes and conflicting tool indexes reject",()->{reject(()->ResponseStream.read(bytes(delta(-1,0,"bad")+terminal(new JSONArray()))));reject(()->ResponseStream.read(bytes(delta(128,0,"bad")+terminal(new JSONArray()))));reject(()->ResponseStream.read(bytes(delta(0,0,"bad")+terminal(new JSONArray().put(new JSONObject().put("type","web_search_call"))))));});
            test("CRLF stream and comments accepted",()->check(ResponseStream.read(bytes((": keepalive\n\n"+delta(0,0,"ok")+terminal(new JSONArray())).replace("\n","\r\n"))).equals("ok"),"SSE framing"));
            test("Terminal incomplete status rejects usable text",()->reject(()->ResponseStream.read(bytes(event(new JSONObject().put("type","response.completed").put("response",new JSONObject().put("status","incomplete").put("output",new JSONArray().put(message(plan())))))))));
            test("Interrupted stream never exposes a plan",()->reject(()->ResponseStream.read(bytes(delta(0,0,plan())))));
            test("DONE marker is not completion",()->reject(()->ResponseStream.read(bytes(delta(0,0,plan())+"data: [DONE]\n\n"))));
            test("Incomplete and failed responses reject accumulated plan",()->{for(String type:List.of("response.failed","response.incomplete","error"))reject(()->ResponseStream.read(bytes(delta(0,0,plan())+event(new JSONObject().put("type",type).put("response",new JSONObject().put("error",new JSONObject().put("code","subscription_sharing_usage_limit_exceeded")))))));});
            test("Refusal blocks fallback text",()->reject(()->ResponseStream.read(bytes(delta(0,0,plan())+event(new JSONObject().put("type","response.refusal.delta").put("delta","no"))+terminal(new JSONArray())))));
            test("Terminal refusal blocks actions",()->{JSONObject refused=new JSONObject().put("type","message").put("content",new JSONArray().put(new JSONObject().put("type","refusal").put("refusal","no")));reject(()->ResponseStream.read(bytes(delta(0,0,plan())+terminal(new JSONArray().put(refused)))));});
            test("Empty and oversized text rejected",()->{reject(()->ResponseStream.read(bytes(terminal(new JSONArray()))));reject(()->ResponseStream.read(bytes(delta(0,0,"x".repeat(24001))+terminal(new JSONArray()))));});
            test("Completed source metadata preserved",()->{JSONObject tool=new JSONObject().put("type","web_search_call").put("id","synthetic-source");JSONObject response=ResponseStream.completed(bytes(delta(1,0,"answer")+terminal(new JSONArray().put(tool))));check(response.getJSONArray("output").getJSONObject(0).getString("id").equals("synthetic-source"),"Preserve source item");});
            test("Strict planner parses thin completion through mock transport",()->{AccountSession account=new AccountSession(){public String accessToken(){return "synthetic-only";}public String selectedModel(){return "fixture";}public void selectModel(String model){}};HttpsTransport transport=(method,url,headers,body)->{JSONObject request=new JSONObject(new String(body,StandardCharsets.UTF_8));check(!request.getBoolean("store")&&request.getJSONObject("text").getJSONObject("format").getBoolean("strict"),"Strict no-store request");JSONObject context=new JSONObject(request.getJSONArray("input").getJSONObject(0).getString("content"));check(context.getJSONArray("tasks").length()==0&&context.getJSONArray("recent_history").length()==0,"Synthetic empty context");return new HttpsTransport.Reply(200,bytes(delta(0,0,plan())+terminal(new JSONArray())),()->{});};PlanningContext context=new PlanningContext("List my open reminders",new AgentRepository.State(new ArrayList<>(),new TreeMap<>(),1,"synthetic"),ZonedDateTime.parse("2026-11-04T09:00:00+05:30[Asia/Kolkata]"),new JSONArray());check(new ChatGptProvider(account,transport).plan(context).actions.size()==1,"Provider end to end without execution");});
            test("Battery guard at 29/30 and unavailable battery",()->{check(!LocalModel.policy(29,false,0),"29 blocked");check(LocalModel.policy(30,false,0),"30 allowed");check(!LocalModel.policy(-1,false,0),"Unknown blocked");});
            test("Battery saver and severe thermal block inference",()->{check(!LocalModel.policy(80,true,0),"Saver blocked");check(!LocalModel.policy(80,false,PowerManager.THERMAL_STATUS_SEVERE),"Severe blocked");check(LocalModel.policy(80,false,PowerManager.THERMAL_STATUS_MODERATE),"Moderate allowed");});
            test("Morning canonical save and date replacement without any model",()->{
                String name="verification_morning_"+UUID.randomUUID();
                try{
                    LifeStore store=new LifeStore(getTargetContext(),name);List<String> captured=new ArrayList<>();
                    MorningCheckIn saver=new MorningCheckIn((id,date,text)->store.change(id,state->{MorningCheckIn.put(state,date,text);return "saved";}),(group,text)->captured.add(group));
                    LocalDate date=LocalDate.of(2026,11,4);String request=UUID.randomUUID().toString();
                    check(saver.save(request,date,"  I want to read  ").indexed,"Optional index succeeded");
                    saver.save(request,date,"I want to read");
                    saver.save(UUID.randomUUID().toString(),date,"I want to walk");
                    saver.save(UUID.randomUUID().toString(),date.minusDays(1),"Earlier note");
                    JSONArray rows=store.read().getJSONArray("checkins");check(rows.length()==2,"One canonical entry per date, retry-safe");
                    int found=0;for(int i=0;i<rows.length();i++)if(rows.getJSONObject(i).getString("date").equals(date.toString())){found++;check(rows.getJSONObject(i).getString("note").equals("I want to walk"),"Latest saved edit preserved");}
                    check(found==1&&captured.get(0).equals("morning:2026-11-04"),"Stable capture group");
                }finally{getTargetContext().deleteSharedPreferences(name);}
            });
            test("Failed canonical morning save stops optional processing",()->{
                boolean[] indexed={false};MorningCheckIn saver=new MorningCheckIn((id,date,text)->{throw new IOException("Synthetic storage failure");},(group,text)->indexed[0]=true);
                reject(()->saver.save(UUID.randomUUID().toString(),LocalDate.of(2026,11,4),"My plan"));check(!indexed[0],"No subsequent indexing or successful result");
            });
            test("Failed indexing does not misreport a committed morning note",()->{
                String[] canonical={null};MorningCheckIn saver=new MorningCheckIn((id,date,text)->canonical[0]=text,(group,text)->{throw new IOException("Synthetic index failure");});
                check(!saver.save(UUID.randomUUID().toString(),LocalDate.of(2026,11,4),"  My plan  ").indexed&&"My plan".equals(canonical[0]),"Canonical note preserved, secondary work reported pending");
            });
            test("Morning input bounds preserve longer notes without pretending they were indexed",()->{
                int[] writes={0};MorningCheckIn saver=new MorningCheckIn((id,date,text)->writes[0]++,(group,text)->{throw new AssertionError("Oversized capture must not run");});
                LocalDate day=LocalDate.of(2026,11,4);check(!saver.save(UUID.randomUUID().toString(),day,"x".repeat(3000)).indexed&&writes[0]==1,"Long note saved with indexing pending");
                reject(()->saver.save(UUID.randomUUID().toString(),day,"x".repeat(6001)));check(writes[0]==1,"Invalid input cannot change journal");
            });
            test("Broader attention is absent from home and available only in reviews",()->{
                check(!CarePolicy.showBroaderAttention(CarePolicy.Surface.HOME),"Home must not become a backlog or guilt surface");
                for(var surface:List.of(CarePolicy.Surface.NIGHT_REVIEW,CarePolicy.Surface.WEEKLY_REVIEW,CarePolicy.Surface.REQUESTED_REVIEW))check(CarePolicy.showBroaderAttention(surface),"Review can revisit other matters");
                check(CarePolicy.activeFocusLimit()==2,"At most two active pursuits");
            });
            test("Reflection journal upgrades without rewriting old facts or check-ins",()->{
                String name="verification_reflection_upgrade_"+UUID.randomUUID();
                try{var preferences=getTargetContext().getSharedPreferences(name,0);preferences.edit().putString("state","{\"version\":1,\"facts\":{\"interest\":{\"value\":\"guitar\"}},\"checkins\":[{\"id\":\"old-checkin\"}]}").commit();LifeStore store=new LifeStore(getTargetContext(),name);JSONObject before=store.read();check(before.getJSONArray("reflections").length()==0,"Missing reflection collection becomes empty");new ReflectionStore(store).save(UUID.randomUUID().toString(),LocalDate.of(2026,11,4),"night",ReflectionStore.prompt("night"),"A short walk helped me settle.",OffsetDateTime.parse("2026-11-04T22:00:00+05:30"));JSONObject after=store.read();check(after.getJSONObject("facts").toString().equals(before.getJSONObject("facts").toString())&&after.getJSONArray("checkins").toString().equals(before.getJSONArray("checkins").toString()),"Existing data unchanged");}finally{getTargetContext().deleteSharedPreferences(name);}
            });
            test("Reflection edits and retries stay distinct from goals, mood and daily logs",()->{
                String name="verification_reflection_edits_"+UUID.randomUUID();
                try{LifeStore journal=new LifeStore(getTargetContext(),name);ReflectionStore store=new ReflectionStore(journal);LocalDate date=LocalDate.of(2026,11,4);OffsetDateTime now=OffsetDateTime.parse("2026-11-04T22:00:00+05:30");String id=UUID.randomUUID().toString();store.save(id,date,"night","What helped?","Quiet time helped.",now);store.save(id,date,"night","What helped?","Quiet time helped.",now);store.save(UUID.randomUUID().toString(),date,"night","What helped?","Music helped too.",now.plusMinutes(5));store.save(UUID.randomUUID().toString(),date,"weekly","What mattered?","I returned to reading.",now);JSONArray rows=store.list(date,date);check(rows.length()==2,"One night and one weekly entry, no duplicate retry");for(int i=0;i<rows.length();i++)if(rows.getJSONObject(i).getString("kind").equals("night")){JSONObject row=rows.getJSONObject(i);check(row.getString("text").equals("Music helped too.")&&row.getString("created_at").equals(now.toString()),"Latest edit retains creation time");check(row.getString("source").equals("explicit_self_report")&&!row.has("score"),"Unscored explicit reflection");}JSONObject state=journal.read();check(state.getJSONArray("checkins").length()==0&&state.getJSONArray("moods").length()==0&&state.getJSONObject("facts").length()==0,"No silent reinterpretation");}finally{getTargetContext().deleteSharedPreferences(name);}
            });
            test("Reflection invalid input cannot mutate the journal",()->{
                String name="verification_reflection_invalid_"+UUID.randomUUID();
                try{LifeStore journal=new LifeStore(getTargetContext(),name);ReflectionStore store=new ReflectionStore(journal);String before=journal.read().toString();LocalDate date=LocalDate.of(2026,11,4);OffsetDateTime now=OffsetDateTime.parse("2026-11-04T22:00:00+05:30");reject(()->store.save(UUID.randomUUID().toString(),date.plusDays(1),"night","","future",now));reject(()->store.save(UUID.randomUUID().toString(),date,"score","","not a cadence",now));reject(()->store.save(UUID.randomUUID().toString(),date,"night",""," ",now));reject(()->store.save(UUID.randomUUID().toString(),date,"night","","x".repeat(6001),now));check(journal.read().toString().equals(before),"No rejected-write side effects");}finally{getTargetContext().deleteSharedPreferences(name);}
            });
            test("Reflection deletion is retry-safe and old save retries cannot resurrect it",()->{
                String name="verification_reflection_remove_"+UUID.randomUUID();
                try{ReflectionStore store=new ReflectionStore(new LifeStore(getTargetContext(),name));LocalDate date=LocalDate.of(2026,11,4);OffsetDateTime now=OffsetDateTime.parse("2026-11-04T22:00:00+05:30");String save=UUID.randomUUID().toString(),remove=UUID.randomUUID().toString();store.save(save,date,"anytime","","A small insight.",now);store.remove(remove,save);store.remove(remove,save);store.save(save,date,"anytime","","A small insight.",now);check(store.list(date,date).length()==0,"Deleted reflection remains absent on old retries");}finally{getTargetContext().deleteSharedPreferences(name);}
            });
            test("Reflection tools require exact quoted content and explicit deletion",()->{
                var preferences=getTargetContext().getSharedPreferences("life_journal",0);String before=preferences.getString("state",null);
                try{String text="Quiet time helped me feel settled.";JSONObject args=new JSONObject().put("date",LocalDate.now().toString()).put("kind","anytime").put("text",text);reject(()->CoachActions.execute(getTargetContext(),UUID.randomUUID().toString(),"Save a different thought",new AgentPlan.Action("save_reflection",args)));String id=UUID.randomUUID().toString();check(CoachActions.execute(getTargetContext(),id,"Save this reflection: "+text,new AgentPlan.Action("save_reflection",args)).contains("saved"),"Explicit reflection saved");check(CoachActions.execute(getTargetContext(),UUID.randomUUID().toString(),"Read my reflections",new AgentPlan.Action("read_reflections",new JSONObject().put("days",1))).contains(text),"Explicit bounded read");reject(()->CoachActions.execute(getTargetContext(),UUID.randomUUID().toString(),"Hello",new AgentPlan.Action("delete_reflection",new JSONObject().put("reflection_id",id))));check(CoachActions.execute(getTargetContext(),UUID.randomUUID().toString(),"Delete that reflection",new AgentPlan.Action("delete_reflection",new JSONObject().put("reflection_id",id))).contains("removed"),"Explicit deletion");reject(()->CoachActions.action(new AgentPlan(List.of(new AgentPlan.Action("save_reflection",args),new AgentPlan.Action("list_tasks",new JSONObject().put("filter","open"))),"",List.of())));}finally{if(before==null)preferences.edit().remove("state").commit();else preferences.edit().putString("state",before).commit();new java.io.File(getTargetContext().getFilesDir(),"about-me.md").delete();}
            });
            test("Narrative night saves preserve previous structured logs and metadata",()->{
                String name="verification_night_"+UUID.randomUUID();try{LifeStore journal=new LifeStore(getTargetContext(),name);LocalDate date=LocalDate.of(2026,11,4);journal.change(UUID.randomUUID().toString(),state->{state.getJSONArray("checkins").put(new JSONObject().put("id","night:"+date).put("note","Earlier note").put("minutes","35").put("social",true).put("social_feedback","Enjoyed meeting friends"));state.getJSONArray("activities").put(new JSONObject().put("id","night:"+date).put("minutes",35));state.getJSONArray("social").put(new JSONObject().put("id","earlier-social").put("feedback","Enjoyed it"));return "fixture";});JSONObject before=journal.read();NightCheckIn saver=new NightCheckIn(journal);String request=UUID.randomUUID().toString();saver.save(request,date," A quiet day. ");saver.save(request,date,"A quiet day.");saver.save(UUID.randomUUID().toString(),date,"A walk helped me unwind.");JSONObject after=journal.read();check(after.getJSONArray("checkins").length()==1&&after.getJSONArray("checkins").getJSONObject(0).getString("note").equals("A walk helped me unwind."),"Latest narrative, no duplicate retry");check(after.getJSONArray("checkins").getJSONObject(0).getString("minutes").equals("35")&&after.getJSONArray("checkins").getJSONObject(0).getBoolean("social"),"Legacy metadata preserved");check(after.getJSONArray("activities").toString().equals(before.getJSONArray("activities").toString())&&after.getJSONArray("social").toString().equals(before.getJSONArray("social").toString()),"Unmentioned categories remain intact");}finally{getTargetContext().deleteSharedPreferences(name);}
            });
            test("New narrative check-ins never invent zero activity, social absence or mood scores",()->{
                String name="verification_night_new_"+UUID.randomUUID();try{LifeStore journal=new LifeStore(getTargetContext(),name);NightCheckIn saver=new NightCheckIn(journal);LocalDate date=LocalDate.of(2026,11,4);saver.save(UUID.randomUUID().toString(),date,"I rested today.");JSONObject state=journal.read(),entry=state.getJSONArray("checkins").getJSONObject(0);check(!entry.has("minutes")&&!entry.has("social")&&!entry.has("mood"),"Unreported is unknown");check(state.getJSONArray("activities").length()==0&&state.getJSONArray("social").length()==0&&state.getJSONArray("moods").length()==0,"No invented category records");String before=state.toString();reject(()->saver.save(UUID.randomUUID().toString(),date,"x".repeat(6001)));check(journal.read().toString().equals(before),"Invalid save preserves existing account");}finally{getTargetContext().deleteSharedPreferences(name);}
            });
            for(String label:IntegrationChecks.run(this)){test(label,()->{});}
            for(String label:app.still.ConnectionUiChecks.run(this)){test(label,()->{});}
            result.putString("stream",passed+" synthetic verification groups passed. No personal data or live network used.\n");
        }catch(Throwable failure){code=Activity.RESULT_CANCELED;result.putString("stream","FAILED after "+passed+" groups: "+failure+"\n");}
        finish(code,result);
    }
}
