package app.still.agent;

import android.content.*;
import app.still.*;
import org.json.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Uses the same preferences transaction as TaskStore, preventing partial batch writes. Call on the main thread. */
public final class AndroidAgentRepository implements AgentRepository {
    private final Context context; private final SharedPreferences prefs;
    public AndroidAgentRepository(Context context) { this.context=context.getApplicationContext(); prefs=this.context.getSharedPreferences("still_tasks",Context.MODE_PRIVATE); }
    @Override public State load() {
        try {
            String tasks=prefs.getString("tasks","[]"),defaults=prefs.getString("agent_defaults","{}");
            JSONObject json=new JSONObject(defaults); SortedMap<String,String> values=new TreeMap<>(); values.put("reminder_time","09:00"); values.put("snooze_minutes","10");
            Iterator<String> keys=json.keys(); while(keys.hasNext()) { String key=keys.next(); values.put(key,json.getString(key)); }
            byte[] digest=MessageDigest.getInstance("SHA-256").digest((tasks+"|"+defaults).getBytes(StandardCharsets.UTF_8)); StringBuilder hash=new StringBuilder(); for(byte b:digest) hash.append(String.format(Locale.ROOT,"%02x",b));
            return new State(new TaskStore(context).all(),values,prefs.getInt("next_id",1),hash.toString());
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AndroidAgentRepository","catch_1",e); throw new IllegalStateException("Could not load assistant state.",e); }
    }
    @Override public JSONObject receipt(String id) {
        try { return new JSONObject(prefs.getString("agent_receipts","{}")).optJSONObject(id); }
        catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AndroidAgentRepository","catch_2",e); throw new IllegalStateException("Could not read action history.",e); }
    }
    @Override public void commit(State state,String id,JSONObject receipt) {
        if(!load().revision.equals(state.revision)) throw new ActionExecutor.StaleContextException();
        try {
            JSONArray tasks=new JSONArray(); for(Task t:state.tasks) tasks.put(t.json());
            JSONObject receipts=new JSONObject(prefs.getString("agent_receipts","{}")); receipts.put(id,receipt);
            if(!prefs.edit().putString("tasks",tasks.toString()).putInt("next_id",state.nextId).putString("agent_defaults",new JSONObject(state.defaults).toString()).putString("agent_receipts",receipts.toString()).commit()) throw new IllegalStateException("Could not save assistant actions.");
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AndroidAgentRepository","catch_3",e); throw new IllegalStateException("Could not save assistant actions.",e); }
    }
    public static ReminderScheduler scheduler(Context context) {
        return new ReminderScheduler() {
            public void cancel(int id) { AlarmEngine.cancel(context,id); }
            public boolean schedule(Task task) { return AlarmEngine.schedule(context,task); }
            public void refresh() { AlarmEngine.refreshService(context); }
        };
    }
    public static int snoozeMinutes(Context context) {
        try { String text=context.getSharedPreferences("still_tasks",0).getString("agent_defaults","{}"); return Math.max(1,Math.min(120,Integer.parseInt(new JSONObject(text).optString("snooze_minutes","10")))); }
        catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AndroidAgentRepository","catch_4",e); return 10; }
    }
}
