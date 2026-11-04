package app.still.agent;

import org.json.*;
import java.util.*;

/** Fast explicit routing works offline; the model can also choose the same bounded tool. */
public final class CompanionRequests {
    public static boolean direct(String input) {
        String s=input.trim().toLowerCase(Locale.ROOT);
        if(s.matches("^(remind me|remind|snooze|complete|reschedule|set (an? )?alarm|move my reminder).*")) return false;
        return s.matches("^(open|show|browse) (my |the )?(savour|food app|food memories)[.!?]*$");
    }
    public static boolean memoryQuery(String input){return input.trim().toLowerCase(Locale.ROOT).matches("(?s)^(search|find|show) (my )?(saved food memories|food memories|previously liked dishes)\\b.*");}
    public static AgentPlan directPlan(String prompt) throws JSONException { return new AgentPlan(List.of(new AgentPlan.Action("open_food_app",new JSONObject().put("request",prompt))),"",List.of()); }
    public static String request(AgentPlan plan) throws JSONException {
        boolean found=plan.actions.stream().anyMatch(a->a.tool.equals("open_food_app")); if(!found) return null;
        if(plan.actions.size()!=1) throw new IllegalArgumentException("Open Savour as a separate request; no reminder changes were applied.");
        JSONObject args=plan.actions.get(0).args; AgentPlan.only(args,"request"); String request=args.getString("request");
        if(request.isBlank()||request.length()>2000) throw new IllegalArgumentException("Food requests must contain 1–2,000 characters."); return request;
    }
}
