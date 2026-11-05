package app.still.agent;

import android.content.Context;
import android.os.*;
import app.still.auth.*;
import app.still.CompanionApps;
import org.json.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Application-scoped orchestration survives screen rotation; network work never runs on the UI thread. */
public final class AgentCoordinator {
    private static AgentCoordinator instance;
    private final Context context; private final AgentJournal journal; private final AndroidAgentRepository repository;
    private final ExecutorService worker=app.simplify.diagnostics.DiagnosticExecutors.single("AgentCoordinator"); private final Handler main=new Handler(Looper.getMainLooper());
    private final Set<Runnable> observers=new HashSet<>(); private boolean busy; private String locationRequestId="",locationRequestInput="";private boolean locationPermissionClaimed;
    public static synchronized AgentCoordinator get(Context context) { if(instance==null) instance=new AgentCoordinator(context.getApplicationContext()); return instance; }
    private AgentCoordinator(Context context) {
        this.context=context; this.journal=new AgentJournal(context); this.repository=new AndroidAgentRepository(context);
        JSONArray runs=journal.all();
        for(int i=0;i<runs.length();i++) try { JSONObject r=runs.getJSONObject(i); if(r.optString("status").equals("thinking")) { JSONObject receipt=repository.receipt(r.getString("id")); journal.update(r.getString("id"),r.getString("input"),receipt==null?"failed":"done",receipt==null?"Interrupted before completion. Tap Retry to resume safely.":format(receipt)); } } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_1",e); throw new IllegalStateException(e); }
    }
    public void observe(Runnable observer) { observers.add(observer); }
    public void remove(Runnable observer) { observers.remove(observer); }
    public boolean claimSearchLocationPermission(){if(locationRequestId.isEmpty()||locationPermissionClaimed)return false;locationPermissionClaimed=true;return true;}
    public void searchLocationPermissionResult(boolean granted){String id=locationRequestId,text=locationRequestInput;locationRequestId="";locationRequestInput="";locationPermissionClaimed=false;if(id.isEmpty())return;if(granted)run(id,text,0);else{app.simplify.diagnostics.FailureLog.signal("search","location_permission","denied",null,id);fail(id,text,"Location was not shared. Include a city in your search, or allow approximate location in Android settings.");}}
    public boolean busy() { return busy; }
    public JSONArray history() { return journal.all(); }
    public String submit(String input) {if(busy)throw new IllegalStateException("Your agent is still working. Your words have not been sent.");locationRequestId="";locationRequestInput="";locationPermissionClaimed=false;String id=UUID.randomUUID().toString();run(id,input,0);return id;}
    public void retry(String id,String input) { run(id,input,0); }
    private void changed() { for(Runnable observer:new ArrayList<>(observers)) observer.run(); }
    private void run(String id,String input,int retries) {
        if(busy&&retries==0) return;
        if(input==null||input.isBlank()||input.length()>2000) throw new IllegalArgumentException("Use a request between 1 and 2,000 characters.");
        PlanningContext snapshot;
        try {
            try{new app.still.updates.UpdateStore(context).capture(id,input);}catch(RuntimeException ignored){app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_2",ignored);}
            journal.update(id,input,"thinking","");
            snapshot=new PlanningContext(input,repository.load(),ZonedDateTime.now(),journal.context());
        } catch(RuntimeException e) {app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_3",e); busy=false; changed(); throw e; }
        busy=true; changed();
        worker.submit(()->{
            try {
                org.json.JSONObject lifeState=new app.still.life.LifeStore(context).read();
                app.still.coach.CoachStore coach=new app.still.coach.CoachStore(context); if(lifeState.getJSONObject("config").optBoolean("monthly_enabled",true))coach.review(ZonedDateTime.now(),lifeState.getJSONArray("moods"),false);
                snapshot.life=new JSONObject().put("location_plans",app.still.search.LocationPlans.context(lifeState,ZonedDateTime.now())).put("profile",lifeState.getJSONObject("facts")).put("settings",lifeState.getJSONObject("config")).put("activity_review",new app.still.life.LifeAudit(lifeState,ZonedDateTime.now()).summary()).put("coach",coach.context());
                if(!lifeState.getJSONObject("config").optBoolean("monthly_enabled",true))snapshot.life.getJSONObject("coach").getJSONObject("documents").put("approach","Monthly adaptation is off. Follow the user-authored agent and goals documents.");
                if(lifeState.getJSONObject("config").optBoolean("share_mood_with_ai",false)){JSONArray recent=new JSONArray(),moods=lifeState.getJSONArray("moods");for(int i=Math.max(0,moods.length()-8);i<moods.length();i++)recent.put(moods.get(i));snapshot.life.put("recent_mood",recent);}
                if(lifeState.getJSONObject("config").optBoolean("share_calendar_with_ai",true)) { var calendar=new app.still.life.DeviceCalendar(context); if(calendar.allowed()) try { snapshot.life.put("upcoming_calendar",calendar.upcoming(Instant.now(),Instant.now().plusSeconds(14*86400))); } catch(Exception ignored) {app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_4",ignored);} }
                app.still.updates.UpdateStore updates=new app.still.updates.UpdateStore(context);JSONArray visibleUpdates=new JSONArray(),allUpdates=updates.list("all","all",false);for(int i=0;i<Math.min(20,allUpdates.length());i++){JSONObject update=allUpdates.optJSONObject(i);if(!update.optString("kind").equals("mood")||lifeState.getJSONObject("config").optBoolean("share_mood_with_ai",false))visibleUpdates.put(update);}snapshot.life.put("updates",visibleUpdates);
                if(app.still.domains.DomainStore.localOwner(context,"app.simplify.grove")||app.still.CompanionData.available(context,"app.simplify.grove"))try{JSONObject learning=app.still.domains.DomainStore.call(context,"app.simplify.grove",UUID.randomUUID().toString(),"get",new JSONObject());snapshot.life.put("learning",new JSONObject().put("skills",learning.optJSONArray("skills")).put("sources",learning.optJSONArray("sources")));}catch(Exception ignored){app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_5",ignored);}
                AgentPlan plan;
                if(app.still.life.LifeRequests.direct(input)!=null) plan=app.still.life.LifeRequests.direct(input);
                else if(Set.of("hi","hello","hey","thanks","thank you").contains(input.toLowerCase(java.util.Locale.ROOT).replaceAll("[.!?]","").trim()))plan=new AgentPlan(List.of(),"I’m here. We can take this one step at a time.",List.of());
                else if(CompanionRequests.memoryQuery(input)) plan=new AgentPlan(List.of(new AgentPlan.Action("search_food_memories",new JSONObject().put("query",input))),"",List.of());
                else if(CompanionRequests.direct(input)) plan=new AgentPlan(List.of(new AgentPlan.Action("open_life_review",new JSONObject().put("mode","food"))),"",List.of());
                else { ChatGptAccount account=ChatGptAccount.get(context); PlanningProvider provider=new app.still.local.RoutedProvider(context); plan=provider.plan(snapshot); }
                if(plan.actions.stream().anyMatch(a->a.tool.equals("web_search"))){
                    if(plan.actions.size()!=1)throw new IllegalArgumentException("Search must be a separate request; no changes were made.");
                    try{String answer=app.still.search.WebSearch.execute(context,input,plan.actions.get(0).args,snapshot.now);main.post(()->{if(new app.still.life.LifeStore(context).config().optBoolean("retain_casual",false))journal.update(id,input,"done",answer);else journal.transientReply(id,input,answer);busy=false;changed();});}
                    catch(app.still.search.CurrentCity.PermissionRequired denied){app.simplify.diagnostics.FailureLog.signal("search","location_permission","required",denied,id);main.post(()->{locationRequestId=id;locationRequestInput=input;locationPermissionClaimed=false;fail(id,input,"Allow approximate location for this nearby search, or include a city.");});}
                    return;
                }
                AgentPlan.Action domain=app.still.domains.DomainActions.action(plan);if(domain!=null){String result=app.still.domains.DomainActions.execute(context,id,input,domain);main.post(()->{journal.update(id,input,"done",result);busy=false;changed();});return;}
                AgentPlan.Action coaching=app.still.coach.CoachActions.action(plan);
                if(coaching!=null){String result=app.still.coach.CoachActions.execute(context,id,input,coaching,snapshot.life.getJSONObject("coach").getJSONObject("documents"));main.post(()->{journal.update(id,input,"done",result);busy=false;changed();});return;}
                if(plan.actions.isEmpty()){String answer=plan.answer.isBlank()?"I’m here. We can take this one step at a time.":plan.answer;main.post(()->{if(new app.still.life.LifeStore(context).config().optBoolean("retain_casual",false))journal.update(id,input,"done",answer);else journal.transientReply(id,input,answer);busy=false;changed();});return;}
                AgentPlan.Action life=app.still.life.LifeActions.action(plan);
                if(life!=null) {
                    if(life.tool.equals("open_life_review")||life.tool.equals("find_social_events")) {
                        String mode=life.tool.equals("find_social_events")?"events":life.args.getString("mode");
                        if(!Set.of("home","morning","night","weekly","calendar","social","profile","settings","events","documents","mood","updates","food","fitness","learning","deals","photos","local_ai").contains(mode)) throw new IllegalArgumentException("Unknown life screen.");
                        String payload=new JSONObject().put("mode",mode).put("query",life.args.optString("query")).toString();
                        main.post(()->{ journal.update(id,input,"life_ready",payload); busy=false; changed(); });
                    } else { String result=app.still.life.LifeActions.execute(context,id,input,life,ZonedDateTime.now()); main.post(()->{ journal.update(id,input,"done",result); busy=false; changed(); }); }
                    return;
                }
                main.post(()->{
                    try {
                        String food=CompanionRequests.request(plan);
                        if(food!=null) {
                            journal.update(id,input,"life_ready",new JSONObject().put("mode","food").put("query",food).toString()); busy=false; changed(); return;
                        }
                        boolean newExecution=repository.receipt(id)==null;
                        ActionExecutor executor=new ActionExecutor(repository,AndroidAgentRepository.scheduler(context),ActionRegistry.standard());
                        JSONObject receipt=executor.execute(id,snapshot.revision,plan,ZonedDateTime.now());
                        if(newExecution&&plan.actions.stream().anyMatch(a->Set.of("complete_task","snooze_task").contains(a.tool)))new app.still.coach.CoachStore(context).change(id,state->{for(var action:plan.actions)if(Set.of("complete_task","snooze_task").contains(action.tool))state.getJSONArray("events").put(new JSONObject().put("kind",action.tool.equals("complete_task")?"completed":"snoozed").put("at",Instant.now().toString()));return "Action outcomes logged.";});
                        journal.update(id,input,"done",format(receipt)); busy=false; changed();
                    } catch(ActionExecutor.StaleContextException e) {app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_6",e); if(retries==0) run(id,input,1); else fail(id,input,"Your tasks kept changing, so no new actions were applied. Retry when ready."); }
                    catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_7",e); fail(id,input,friendly(e)); }
                });
            } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AgentCoordinator","catch_8",e); main.post(()->fail(id,input,friendly(e))); }
        });
    }
    private void fail(String id,String input,String error) { journal.update(id,input,"failed",error); busy=false; changed(); }
    public JSONObject pendingLife() { JSONArray runs=journal.all(); for(int i=0;i<runs.length();i++) { JSONObject run=runs.optJSONObject(i); if(run!=null&&run.optString("status").equals("life_ready")) return run; } return null; }
    public void openedLife(String id) { JSONObject run=find(id); journal.update(id,run.optString("input"),"life_opened",run.optString("output")); changed(); }
    public void finishLife(String id,boolean updated) { JSONObject run=find(id); journal.update(id,run.optString("input"),"done",updated?"Your life journal was updated.":"Opened your life review. Changes are saved on the phone when you choose Save."); changed(); }
    public JSONObject pendingHandoff() {
        JSONArray runs=journal.all(); for(int i=0;i<runs.length();i++) { JSONObject run=runs.optJSONObject(i); if(run!=null&&run.optString("status").equals("handoff")) return run; } return null;
    }
    public void openedHandoff(String id) { JSONObject run=find(id); journal.update(id,run.optString("input"),"opened",run.optString("output")); changed(); }
    public void failedHandoff(String id,String error) { JSONObject run=find(id); journal.update(id,run.optString("input"),"failed",error); changed(); }
    public void finishHandoff(String id,String outcome) {
        JSONObject run=find(id); String text;
        switch(outcome) { case "saved": text="Savour saved your food feedback."; break; case "reviewed": text="Reviewed your food memories in Savour."; break; case "opened_link": text="Opened a restaurant link. Ordering and payment are handled in Swiggy or Zomato."; break; default: text="Savour closed. Simplify did not place an order."; }
        journal.update(id,run.optString("input"),"done",text); changed();
    }
    private JSONObject find(String id) { JSONArray runs=journal.all(); for(int i=0;i<runs.length();i++) { JSONObject run=runs.optJSONObject(i); if(run!=null&&run.optString("id").equals(id)) return run; } throw new IllegalStateException("That handoff is no longer in history."); }
    private static String friendly(Exception e) {
        if(e instanceof JSONException) return "The AI returned an invalid plan. No new actions were applied.";
        if(e instanceof java.net.UnknownHostException||e instanceof java.net.SocketTimeoutException) return "Could not reach ChatGPT. Your saved reminders still work offline. Tap Retry when connected.";
        if(e instanceof IllegalArgumentException||e instanceof IllegalStateException||e instanceof HttpsTransport.ServiceException) return e.getMessage();
        return "The request could not be completed. Saved reminders are unchanged; you can retry safely.";
    }
    private static String format(JSONObject receipt) throws JSONException {
        StringBuilder text=new StringBuilder(); JSONArray results=receipt.getJSONArray("results");
        for(int i=0;i<results.length();i++) { if(i>0) text.append("\n\n"); text.append(results.getString(i)); }
        JSONArray assumptions=receipt.optJSONArray("assumptions"); if(assumptions!=null) for(int i=0;i<assumptions.length();i++) text.append("\n\nUsed: ").append(assumptions.getString(i));
        if(receipt.has("warning")) text.append("\n\n").append(receipt.getString("warning")); return text.toString();
    }
}
