package app.still.agent;

import app.still.Task;
import org.json.*;
import java.time.*;
import java.util.*;

/** Every tool has a small typed contract. Validation happens before any state is persisted. */
public final class ActionRegistry {
    public interface Handler { String apply(AgentRepository.State state,JSONObject args,ZonedDateTime now) throws JSONException; }
    private final Map<String,Handler> handlers=new LinkedHashMap<>();
    public ActionRegistry register(String name,Handler handler) { if(handlers.putIfAbsent(name,handler)!=null) throw new IllegalArgumentException("Duplicate tool"); return this; }
    public String apply(String tool,AgentRepository.State state,JSONObject args,ZonedDateTime now) throws JSONException {
        Handler handler=handlers.get(tool); if(handler==null) throw new IllegalArgumentException("This version of Simplify cannot perform “"+tool+"”.");
        return handler.apply(state,args,now);
    }
    public static ActionRegistry standard() {
        return new ActionRegistry()
            .register("create_task",(s,a,now)->{
                AgentPlan.only(a,"title","due_at","repeat"); String title=title(a.getString("title"));
                long due=due(a.optString("due_at",""),now,true); String repeat=a.optString("repeat","none");
                if(!repeat.equals("none")&&!repeat.equals("daily")) throw new IllegalArgumentException("Unsupported repeat pattern.");
                if(repeat.equals("daily")&&due==0) throw new IllegalArgumentException("A daily reminder needs a time.");
                Task t=new Task(s.nextId++,title,due,repeat.equals("daily")); s.tasks.add(t);
                return (due==0?"Saved to inbox: ":"Reminder saved: ")+title+" [#"+t.id+"]"+(due==0?"":"\n"+displayTime(due,now.getZone()));
            })
            .register("reschedule_task",(s,a,now)->{
                AgentPlan.only(a,"task_id","due_at"); Task t=active(s,a); t.due=due(a.getString("due_at"),now,false); t.state="scheduled";
                ZonedDateTime local=Instant.ofEpochMilli(t.due).atZone(now.getZone()); t.dailyHour=local.getHour(); t.dailyMinute=local.getMinute();
                return "Moved: "+t.title+" [#"+t.id+"]\n"+displayTime(t.due,now.getZone());
            })
            .register("complete_task",(s,a,now)->{
                AgentPlan.only(a,"task_id"); Task t=active(s,a); complete(t,now); return "Completed: "+t.title+" [#"+t.id+"]";
            })
            .register("delete_task",(s,a,now)->{
                AgentPlan.only(a,"task_id"); Task t=s.task(integer(a,"task_id"));
                if(t.state.equals("deleted")) throw new IllegalArgumentException("That reminder is already removed.");
                t.state="deleted";
                return "Removed: "+t.title+" [#"+t.id+"]\nYou can ask to restore it.";
            })
            .register("restore_task",(s,a,now)->{
                AgentPlan.only(a,"task_id","due_at"); Task t=s.task(integer(a,"task_id"));
                if(!t.state.equals("deleted")) throw new IllegalArgumentException("That reminder has not been removed.");
                t.due=due(a.getString("due_at"),now,true);
                if(t.daily&&t.due==0) throw new IllegalArgumentException("A daily reminder needs a future time.");
                t.state=t.due==0?"inbox":"scheduled";
                if(t.daily) { ZonedDateTime local=Instant.ofEpochMilli(t.due).atZone(now.getZone()); t.dailyHour=local.getHour(); t.dailyMinute=local.getMinute(); }
                return "Restored: "+t.title+" [#"+t.id+"]"+(t.due==0?" · Inbox":"\n"+displayTime(t.due,now.getZone()));
            })
            .register("snooze_task",(s,a,now)->{
                AgentPlan.only(a,"task_id","minutes"); Task t=active(s,a);
                int minutes=a.has("minutes")?integer(a,"minutes"):Integer.parseInt(s.defaults.getOrDefault("snooze_minutes","10"));
                if(minutes<1||minutes>120) throw new IllegalArgumentException("Snooze must be between 1 and 120 minutes.");
                t.due=now.plusMinutes(minutes).toInstant().toEpochMilli(); t.state="scheduled";
                return "Snoozed "+minutes+" minutes: "+t.title+" [#"+t.id+"]";
            })
            .register("set_preference",(s,a,now)->{
                AgentPlan.only(a,"key","value"); String key=a.getString("key"),value=a.getString("value");
                if(key.equals("reminder_time")) { if(!value.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]")) throw new IllegalArgumentException("Default time must use HH:mm."); }
                else if(key.equals("snooze_minutes")) { int n; try { n=Integer.parseInt(value); } catch(NumberFormatException e) {app.simplify.diagnostics.FailureLog.capture("ActionRegistry","catch_1",e); throw new IllegalArgumentException("Invalid snooze preference."); } if(n<1||n>120) throw new IllegalArgumentException("Snooze must be between 1 and 120 minutes."); }
                else throw new IllegalArgumentException("That preference cannot be changed by the agent.");
                s.defaults.put(key,value); return "Saved preference: "+key.replace('_',' ')+" = "+value;
            })
            .register("list_tasks",(s,a,now)->{
                AgentPlan.only(a,"filter"); String filter=a.optString("filter","open");
                if(!Set.of("all","open","today","inbox","done","removed").contains(filter)) throw new IllegalArgumentException("Unsupported task filter.");
                StringBuilder result=new StringBuilder(); int count=0;
                for(Task t:s.tasks) {
                    if(t.state.equals("deleted")!=filter.equals("removed")) continue;
                    boolean done=t.state.equals("done"),today=t.due>0&&Instant.ofEpochMilli(t.due).atZone(now.getZone()).toLocalDate().equals(now.toLocalDate());
                    if(filter.equals("open")&&done||filter.equals("today")&&(!today||done)||filter.equals("inbox")&&!t.state.equals("inbox")||filter.equals("done")&&!done) continue;
                    if(count++<30) result.append("• ").append(t.title).append(" [#").append(t.id).append("]").append(t.due>0?" · "+displayTime(t.due,now.getZone()):" · Inbox").append(done?" · Completed":"").append('\n');
                }
                if(count==0) return "No matching tasks."; if(count>30) result.append("And ").append(count-30).append(" more."); return result.toString().trim();
            });
    }
    private static Task active(AgentRepository.State state,JSONObject args) throws JSONException { Task t=state.task(integer(args,"task_id")); if(t.state.equals("done")) throw new IllegalArgumentException("That task is already completed."); if(t.state.equals("deleted")) throw new IllegalArgumentException("That reminder is removed. Restore it first."); return t; }
    private static int integer(JSONObject args,String key) throws JSONException { Object raw=args.get(key); if(!(raw instanceof Number)||((Number)raw).doubleValue()!=((Number)raw).intValue()) throw new IllegalArgumentException("Invalid integer argument."); return ((Number)raw).intValue(); }
    private static String title(String title) { if(title==null||title.isBlank()||title.length()>240) throw new IllegalArgumentException("Task titles must contain 1–240 characters."); return title.trim(); }
    private static long due(String value,ZonedDateTime now,boolean allowInbox) {
        if(value.isEmpty()&&allowInbox) return 0;
        try { long time=OffsetDateTime.parse(value).toInstant().toEpochMilli(); if(time<=now.toInstant().toEpochMilli()||time>now.plusYears(5).toInstant().toEpochMilli()) throw new IllegalArgumentException("Choose a future reminder within five years."); return time; }
        catch(java.time.format.DateTimeParseException e) {app.simplify.diagnostics.FailureLog.capture("ActionRegistry","catch_2",e); throw new IllegalArgumentException("The model did not supply an unambiguous date and timezone."); }
    }
    private static void complete(Task task,ZonedDateTime now) {
        if(!task.daily) { task.state="done"; return; }
        ZonedDateTime next=now.withHour(task.dailyHour).withMinute(task.dailyMinute).withSecond(0).withNano(0);
        long after=Math.max(now.toInstant().toEpochMilli(),task.due); while(next.toInstant().toEpochMilli()<=after) next=next.plusDays(1);
        task.due=next.toInstant().toEpochMilli(); task.state="scheduled";
    }
    private static String displayTime(long due,ZoneId zone) { return java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a",Locale.getDefault()).format(Instant.ofEpochMilli(due).atZone(zone)); }
}
