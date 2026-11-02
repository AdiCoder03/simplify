package app.still.agent;
import app.still.CommandParser;
import java.time.*;
import java.util.*;
import org.json.*;

public final class OfflinePlanningProvider implements PlanningProvider {
    public AgentPlan plan(PlanningContext context) throws Exception {
        CommandParser.Result result=CommandParser.parse(context.message,context.now);
        if(result.due()==0) throw new IllegalStateException("Connect ChatGPT for this request. You can still use Add a reminder for offline tasks.");
        JSONObject args=new JSONObject().put("title",result.title()).put("due_at",Instant.ofEpochMilli(result.due()).atZone(context.now.getZone()).toOffsetDateTime().toString()).put("repeat",result.daily()?"daily":"none");
        return new AgentPlan(List.of(new AgentPlan.Action("create_task",args)),"",List.of());
    }
}
