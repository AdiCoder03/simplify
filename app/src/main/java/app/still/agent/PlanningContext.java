package app.still.agent;

import app.still.Task;
import org.json.*;
import java.time.*;

public final class PlanningContext {
    public final String message,revision; public final ZonedDateTime now; public final AgentRepository.State state; public final JSONArray history;
    public PlanningContext(String message,AgentRepository.State state,ZonedDateTime now,JSONArray history) { this.message=message; this.revision=state.revision; this.state=state; this.now=now; this.history=history; }
    public JSONObject json() throws JSONException {
        JSONArray tasks=new JSONArray(); int count=0;
        for(Task t:state.tasks) if(!t.state.equals("done")&&count++<150) tasks.put(new JSONObject().put("id",t.id).put("title",t.title).put("state",t.state).put("due_at",t.due==0?"":Instant.ofEpochMilli(t.due).atZone(now.getZone()).toOffsetDateTime().toString()).put("repeat",t.daily?"daily":"none"));
        return new JSONObject().put("message",message).put("now",now.toOffsetDateTime().toString()).put("timezone",now.getZone().getId()).put("defaults",new JSONObject(state.defaults)).put("tasks",tasks).put("tasks_truncated",count>150).put("recent_history",history);
    }
}
