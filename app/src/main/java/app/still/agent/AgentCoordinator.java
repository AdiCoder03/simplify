package app.still.agent;

import android.content.Context;
import android.os.*;
import app.still.auth.*;
import org.json.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Application-scoped orchestration survives screen rotation; network work never runs on the UI thread. */
public final class AgentCoordinator {
    private static AgentCoordinator instance;
    private final Context context; private final AgentJournal journal; private final AndroidAgentRepository repository;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(); private final Handler main=new Handler(Looper.getMainLooper());
    private final Set<Runnable> observers=new HashSet<>(); private boolean busy;
    public static synchronized AgentCoordinator get(Context context) { if(instance==null) instance=new AgentCoordinator(context.getApplicationContext()); return instance; }
    private AgentCoordinator(Context context) {
        this.context=context; this.journal=new AgentJournal(context); this.repository=new AndroidAgentRepository(context);
        JSONArray runs=journal.all();
        for(int i=0;i<runs.length();i++) try { JSONObject r=runs.getJSONObject(i); if(r.optString("status").equals("thinking")) { JSONObject receipt=repository.receipt(r.getString("id")); journal.update(r.getString("id"),r.getString("input"),receipt==null?"failed":"done",receipt==null?"Interrupted before completion. Tap Retry to resume safely.":format(receipt)); } } catch(JSONException e) { throw new IllegalStateException(e); }
    }
    public void observe(Runnable observer) { observers.add(observer); }
    public void remove(Runnable observer) { observers.remove(observer); }
    public boolean busy() { return busy; }
    public JSONArray history() { return journal.all(); }
    public void submit(String input) { run(UUID.randomUUID().toString(),input,0); }
    public void retry(String id,String input) { run(id,input,0); }
    private void changed() { for(Runnable observer:new ArrayList<>(observers)) observer.run(); }
    private void run(String id,String input,int retries) {
        if(busy&&retries==0) return;
        if(input==null||input.isBlank()||input.length()>2000) throw new IllegalArgumentException("Use a request between 1 and 2,000 characters.");
        PlanningContext snapshot;
        try {
            journal.update(id,input,"thinking","");
            snapshot=new PlanningContext(input,repository.load(),ZonedDateTime.now(),journal.context());
        } catch(RuntimeException e) { busy=false; changed(); throw e; }
        busy=true; changed();
        worker.submit(()->{
            try {
                ChatGptAccount account=ChatGptAccount.get(context);
                PlanningProvider provider=account.connected()?new ChatGptProvider(account,HttpsTransport.system()):new OfflinePlanningProvider();
                AgentPlan plan=provider.plan(snapshot);
                main.post(()->{
                    try {
                        ActionExecutor executor=new ActionExecutor(repository,AndroidAgentRepository.scheduler(context),ActionRegistry.standard());
                        JSONObject receipt=executor.execute(id,snapshot.revision,plan,ZonedDateTime.now());
                        journal.update(id,input,"done",format(receipt)); busy=false; changed();
                    } catch(ActionExecutor.StaleContextException e) { if(retries==0) run(id,input,1); else fail(id,input,"Your tasks kept changing, so no new actions were applied. Retry when ready."); }
                    catch(Exception e) { fail(id,input,friendly(e)); }
                });
            } catch(Exception e) { main.post(()->fail(id,input,friendly(e))); }
        });
    }
    private void fail(String id,String input,String error) { journal.update(id,input,"failed",error); busy=false; changed(); }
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
