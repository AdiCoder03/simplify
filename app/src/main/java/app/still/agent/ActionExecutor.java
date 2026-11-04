package app.still.agent;

import app.still.Task;
import org.json.*;
import java.time.*;
import java.util.*;

/** Validates a whole plan on a detached snapshot, then atomically saves effects + receipt. */
public final class ActionExecutor {
    private final AgentRepository repository; private final ReminderScheduler scheduler; private final ActionRegistry registry;
    public ActionExecutor(AgentRepository repository,ReminderScheduler scheduler,ActionRegistry registry) { this.repository=repository; this.scheduler=scheduler; this.registry=registry; }
    public JSONObject execute(String requestId,String revision,AgentPlan plan,ZonedDateTime now) throws JSONException {
        UUID.fromString(requestId);
        JSONObject prior=repository.receipt(requestId); if(prior!=null) { reconcile(repository.load(),prior); return prior; }
        AgentRepository.State state=repository.load();
        if(!state.revision.equals(revision)) throw new StaleContextException();
        if(plan.actions.size()>8) throw new IllegalArgumentException("Too many actions.");
        JSONArray results=new JSONArray();
        for(AgentPlan.Action action:plan.actions) results.put(registry.apply(action.tool,state,action.args,now));
        if(results.length()==0) results.put(plan.answer.isBlank()?"No changes were needed.":plan.answer);
        JSONObject receipt=new JSONObject().put("request_id",requestId).put("results",results).put("action_count",plan.actions.size()).put("assumptions",new JSONArray(plan.assumptions)).put("created_at",now.toInstant().toString());
        // No Android side effects occur before the durable, idempotent commit.
        repository.commit(state,requestId,receipt);
        reconcile(state,receipt);
        return receipt;
    }
    private void reconcile(AgentRepository.State state,JSONObject receipt) {
        boolean unarmed=false;
        for(Task t:state.tasks) {
            try { scheduler.cancel(t.id); if(t.state.equals("scheduled")||t.state.equals("ringing")) unarmed|=!scheduler.schedule(t); }
            catch(RuntimeException e) {app.simplify.diagnostics.FailureLog.capture("ActionExecutor","catch_1",e); unarmed=true; }
        }
        try { scheduler.refresh(); } catch(RuntimeException ignored) {app.simplify.diagnostics.FailureLog.capture("ActionExecutor","catch_2",ignored); unarmed=true; }
        if(unarmed)app.simplify.diagnostics.FailureLog.signal("ActionExecutor","reconcile","alarms_unarmed",null,receipt.optString("request_id"));
        if(unarmed) try { receipt.put("warning","Tasks are saved, but some alarms could not be armed. Open reminder settings."); } catch(JSONException ignored) {app.simplify.diagnostics.FailureLog.capture("ActionExecutor","catch_3",ignored);}
    }
    public static final class StaleContextException extends IllegalStateException { public StaleContextException() { super("Your tasks changed while the assistant was thinking. Re-evaluating is needed before making changes."); } }
}
