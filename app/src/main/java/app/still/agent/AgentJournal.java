package app.still.agent;

import android.content.*;
import org.json.*;
import java.util.*;

/** Local request history, separate from durable action receipts and from encrypted credentials. */
public final class AgentJournal {
    private final SharedPreferences preferences; private JSONObject ephemeral;
    public AgentJournal(Context context) { preferences=context.getSharedPreferences("agent_history",Context.MODE_PRIVATE); }
    public synchronized JSONArray all() {
        try { JSONArray result=new JSONArray(preferences.getString("runs","[]")); if(ephemeral!=null)result.put(new JSONObject(ephemeral.toString())); return result; } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AgentJournal","catch_1",e); throw new IllegalStateException("Could not open assistant history."); }
    }
    public synchronized void update(String id,String input,String status,String output) {
        try {
            if(status.equals("thinking")&&ephemeral!=null&&!ephemeral.optString("id").equals(id))ephemeral=null;
            JSONArray before=all(),after=new JSONArray(); JSONObject record=null;
            for(int i=0;i<before.length();i++) { JSONObject item=before.getJSONObject(i); if(item.optString("id").equals(id)) record=item; else if(!item.optBoolean("ephemeral",false))after.put(item); }
            if(record==null) record=new JSONObject().put("id",id).put("input",input).put("at",System.currentTimeMillis());
            record.remove("ephemeral"); if(ephemeral!=null&&ephemeral.optString("id").equals(id))ephemeral=null; record.put("status",status).put("output",output); after.put(record);
            JSONArray bounded=new JSONArray(); for(int i=Math.max(0,after.length()-100);i<after.length();i++) bounded.put(after.get(i));
            if(!preferences.edit().putString("runs",bounded.toString()).commit()) throw new IllegalStateException("Could not save assistant history.");
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AgentJournal","catch_2",e); throw new IllegalStateException("Could not save assistant history."); }
    }
    public synchronized void transientReply(String id,String input,String output){try{JSONArray before=new JSONArray(preferences.getString("runs","[]")),after=new JSONArray();for(int i=0;i<before.length();i++)if(!before.getJSONObject(i).optString("id").equals(id))after.put(before.get(i));if(!preferences.edit().putString("runs",after.toString()).commit())throw new IllegalStateException("Could not update conversation retention.");ephemeral=new JSONObject().put("id",id).put("input",input).put("output",output).put("status","done").put("at",System.currentTimeMillis()).put("ephemeral",true);}catch(JSONException e){app.simplify.diagnostics.FailureLog.capture("AgentJournal","catch_3",e);throw new IllegalStateException(e);}}
    public synchronized JSONArray context() {
        JSONArray all=all(),result=new JSONArray();
        try { for(int i=Math.max(0,all.length()-6);i<all.length();i++) { JSONObject run=all.getJSONObject(i); if(run.optString("status").equals("done")&&!run.optBoolean("ephemeral",false)) result.put(new JSONObject().put("user",run.getString("input")).put("actual_outcome",run.getString("output"))); } } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AgentJournal","catch_4",e); throw new IllegalStateException(e); }
        return result;
    }
}
