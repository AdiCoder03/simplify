package app.still.life;

import android.content.Context;
import app.still.agent.*;
import org.json.*;
import java.time.*;
import java.util.*;

/** Narrow independent tools; calendar effects are idempotent and never mixed with task transactions. */
public final class LifeActions {
    public static final Set<String> TOOLS=Set.of("save_location_plan","delete_location_plan","read_location_plans","create_calendar_event","list_calendar_events","log_activity","log_social","set_life_preference","update_profile","open_life_review","find_social_events","read_profile","read_checkins","read_life_audit","save_checkin");
    public static AgentPlan.Action action(AgentPlan plan) { boolean found=plan.actions.stream().anyMatch(a->TOOLS.contains(a.tool)); if(!found) return null; if(plan.actions.size()!=1) throw new IllegalArgumentException("Calendar and life actions must be handled as separate requests; no task changes were applied."); return plan.actions.get(0); }
    public static String execute(Context context,String id,String input,AgentPlan.Action action,ZonedDateTime now) throws JSONException {
        JSONObject a=action.args; LifeStore store=new LifeStore(context);
        if(LifeDataTools.TOOLS.contains(action.tool))return LifeDataTools.execute(store,id,input,action.tool,a,now).toString();
        if(Set.of("save_location_plan","delete_location_plan","read_location_plans").contains(action.tool))return app.still.search.LocationPlans.execute(store,id,input,action.tool,a,now);
        if(action.tool.equals("create_calendar_event")) { String result=new DeviceCalendar(context).create(id,new CalendarEventSpec(a)); return store.change(id,state->result); }
        if(action.tool.equals("list_calendar_events")) {
            DeviceCalendar calendar=new DeviceCalendar(context); if(!calendar.allowed()) throw new IllegalStateException("Calendar access is needed. Open Life & calendar in settings to connect it.");
            int days=a.optInt("days",7); if(days<1||days>366) throw new IllegalArgumentException("Choose a calendar window of 1–366 days."); JSONArray events=calendar.upcoming(now.toInstant(),now.plusDays(days).toInstant()); StringBuilder text=new StringBuilder();
            for(int i=0;i<events.length();i++) { JSONObject event=events.getJSONObject(i); text.append("• ").append(event.optString("title")).append(" · ").append(Instant.parse(event.getString("start_at")).atZone(now.getZone()).toLocalDateTime()).append('\n'); } return text.length()==0?"No calendar events in this window.":text.toString().trim();
        }
        String result=store.change(id,state->{
            switch(action.tool) {
                case "log_activity": {
                    String date=date(a.getString("date"),now),label=a.getString("label"); int minutes=a.getInt("minutes"); if(minutes<0||minutes>1440||label.length()>200) throw new IllegalArgumentException("Use 0–1,440 minutes and a short activity label.");
                    state.getJSONArray("activities").put(new JSONObject().put("id",id).put("date",date).put("label",label).put("minutes",minutes)); return "Logged "+minutes+" activity minutes for "+date+".";
                }
                case "log_social": {
                    String date=date(a.getString("date"),now),label=a.getString("label"),feedback=a.optString("feedback"); int rating=a.getInt("rating"); if(label.isBlank()||label.length()>200||feedback.length()>2000||rating<0||rating>5) throw new IllegalArgumentException("Use an event name, feedback under 2,000 characters and a rating from 0–5.");
                    state.getJSONArray("social").put(new JSONObject().put("id",id).put("date",date).put("label",label).put("feedback",feedback).put("rating",rating)); return "Recorded that you attended "+label+" on "+date+".";
                }
                case "set_life_preference": {
                    String key=a.getString("key"),value=a.getString("value"); JSONObject config=state.getJSONObject("config");
                    if(Set.of("morning_time","night_time","weekly_time").contains(key)) { LifeStore.validateTime(value); config.put(key,value); }
                    else if(Set.of("morning_enabled","night_enabled","weekly_enabled","social_goal","profile_learning").contains(key)) { if(!Set.of("true","false").contains(value)) throw new IllegalArgumentException("Use true or false."); config.put(key,Boolean.parseBoolean(value)); if(key.equals("social_goal")&&value.equals("true")&&!config.has("social_goal_started")) config.put("social_goal_started",now.toLocalDate().toString()); }
                    else if(Set.of("weekly_minutes","weekly_day","social_gap_days","social_cooldown_days").contains(key)) { int n=Integer.parseInt(value); if(key.equals("weekly_minutes")&&(n<0||n>10080)||key.equals("weekly_day")&&(n<1||n>7)||Set.of("social_gap_days","social_cooldown_days").contains(key)&&(n<1||n>90)) throw new IllegalArgumentException("That goal value is outside the supported range."); config.put(key,n); }
                    else throw new IllegalArgumentException("That life setting cannot be changed by the agent.");
                    return "Saved: "+key.replace('_',' ')+" = "+value+".";
                }
                case "update_profile": {
                    JSONArray facts=a.getJSONArray("facts"); if(facts.length()>12) throw new IllegalArgumentException("Update at most 12 profile facts at once.");
                    for(int i=0;i<facts.length();i++) { JSONObject f=facts.getJSONObject(i); LifeStore.profile(state,f.getString("operation"),f.getString("key"),f.getString("value"),f.getString("kind"),f.getString("valid_from"),f.getString("valid_until"),f.getString("source"),input); } return "Updated your About me document from your account.";
                }
                default: throw new IllegalArgumentException("Unsupported life action.");
            }
        });
        RoutineReceiver.restore(context); return result;
    }
    public static String date(String value,ZonedDateTime now) { LocalDate date=LocalDate.parse(value); if(date.isAfter(now.toLocalDate())||date.isBefore(now.toLocalDate().minusYears(5))) throw new IllegalArgumentException("Log a date within the past five years, not in the future."); return date.toString(); }
}
