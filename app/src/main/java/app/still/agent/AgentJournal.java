package app.still.agent;

import android.content.*;
import org.json.*;
import java.util.*;

/** Local request history, separate from durable action receipts and from encrypted credentials. */
public final class AgentJournal {
    private final SharedPreferences preferences;
    public AgentJournal(Context context) { preferences=context.getSharedPreferences("agent_history",Context.MODE_PRIVATE); }
    public synchronized JSONArray all() {
        try { return new JSONArray(preferences.getString("runs","[]")); } catch(JSONException e) { throw new IllegalStateException("Could not open assistant history."); }
    }
    public synchronized void update(String id,String input,String status,String output) {
        try {
            JSONArray before=all(),after=new JSONArray(); JSONObject record=null;
            for(int i=0;i<before.length();i++) { JSONObject item=before.getJSONObject(i); if(item.optString("id").equals(id)) record=item; else after.put(item); }
            if(record==null) record=new JSONObject().put("id",id).put("input",input).put("at",System.currentTimeMillis());
            record.put("status",status).put("output",output); after.put(record);
            JSONArray bounded=new JSONArray(); for(int i=Math.max(0,after.length()-100);i<after.length();i++) bounded.put(after.get(i));
            if(!preferences.edit().putString("runs",bounded.toString()).commit()) throw new IllegalStateException("Could not save assistant history.");
        } catch(JSONException e) { throw new IllegalStateException("Could not save assistant history."); }
    }
    public synchronized JSONArray context() {
        JSONArray all=all(),result=new JSONArray();
        try { for(int i=Math.max(0,all.length()-6);i<all.length();i++) { JSONObject run=all.getJSONObject(i); if(run.optString("status").equals("done")) result.put(new JSONObject().put("user",run.getString("input")).put("actual_outcome",run.getString("output"))); } } catch(JSONException e) { throw new IllegalStateException(e); }
        return result;
    }
}
