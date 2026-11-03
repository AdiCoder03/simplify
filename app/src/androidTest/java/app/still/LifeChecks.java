package app.still;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import app.still.life.*;
import app.still.agent.*;
import org.json.*;
import java.time.*;
import java.util.*;
public final class LifeChecks {
 private static void check(boolean v,String m) { if(!v) throw new AssertionError(m); }
 public static List<String> run(Instrumentation runner) throws Exception {
  Context c=runner.getTargetContext(); List<String> passed=new ArrayList<>(); String pref="life_test_"+UUID.randomUUID(); LifeStore store=new LifeStore(c,pref);
  try {
   String id=UUID.randomUUID().toString(); store.change(id,s->{ s.getJSONArray("activities").put(new JSONObject().put("date","2026-11-03").put("minutes",40)); return "saved"; });
   store.change(id,s->{ throw new AssertionError("Idempotent receipt must prevent replay"); });
   check(store.read().getJSONArray("activities").length()==1,"One activity after retry");
   store.change(UUID.randomUUID().toString(),s->{ s.getJSONArray("activities").put(new JSONObject().put("date","2026-11-03").put("minutes",60).put("source","night_total")); s.getJSONObject("config").put("social_goal",true).put("social_goal_started","2026-10-20"); return "saved"; });
   LifeAudit audit=new LifeAudit(store.read(),ZonedDateTime.parse("2026-11-03T22:00:00+05:30[Asia/Kolkata]"));
   check(audit.manualMinutes==60&&audit.activeDays==1&&audit.goalMinutes==0,"Night total replaces workout totals; target stays unset"); check(audit.socialDue&&audit.daysSinceSocial==14,"14 day social gap"); passed.add("Life journal retries, daily activity reconciliation and social audit");
   store.change(UUID.randomUUID().toString(),s->{ LifeStore.profile(s,"upsert","current_city","Mumbai","current_city","","","I live in Mumbai","I live in Mumbai"); LifeStore.profile(s,"upsert","trip","Pune","planned_city","2026-11-04","2026-11-08","Pune next week","Pune next week"); return "profile"; });
   check(LifeStore.city(store.read(),LocalDate.parse("2026-11-05")).equals("Pune"),"Travel city precedence"); check(LifeStore.city(store.read(),LocalDate.parse("2026-11-09")).equals("Mumbai"),"Expired travel city not used");
   boolean rejected=false; try { store.change(UUID.randomUUID().toString(),s->{ LifeStore.profile(s,"upsert","invented","Delhi","current_city","","","not in source","I live in Mumbai"); return "bad"; }); } catch(IllegalArgumentException e) { rejected=true; } check(rejected&&!store.read().getJSONObject("facts").has("invented"),"Ungrounded fact rejected atomically");
   store.change(UUID.randomUUID().toString(),s->{ LifeStore.profile(s,"remove","trip","","fact","","","","forget my trip"); return "removed"; }); check(!LifeStore.profileMarkdown(store.read()).contains("Pune"),"Removed fact disappears from document"); passed.add("Sourced profile edits, removal and dated city resolution");
   JSONObject config=new JSONObject(); ZonedDateTime now=ZonedDateTime.parse("2026-11-04T08:00:00+05:30[Asia/Kolkata]"); check(RoutineSchedule.next("morning",config,now).getHour()==9,"Morning09"); check(RoutineSchedule.next("night",config,now).getHour()==22,"Night22"); ZonedDateTime weekly=RoutineSchedule.next("weekly",config,now); check(weekly.getDayOfWeek()==DayOfWeek.SUNDAY&&weekly.getHour()==15,"Sunday afternoon"); config.put("morning_time","07:15"); check(RoutineSchedule.next("morning",config,now).getDayOfMonth()==5,"Custom passed time schedules tomorrow");
   ZonedDateTime dst=ZonedDateTime.parse("2026-10-31T23:00:00-04:00[America/New_York]"); check(RoutineSchedule.next("night",new JSONObject(),dst).getHour()==22,"Local schedule across DST"); passed.add("Editable daily and weekly schedules across timezones");
   JSONObject spec=new JSONObject().put("title","TEST birthday").put("start_at","2026-11-05T00:00:00+05:30").put("end_at","2026-11-06T00:00:00+05:30").put("all_day",true).put("recurrence","yearly").put("timezone","Asia/Kolkata"); CalendarEventSpec event=new CalendarEventSpec(spec); check(event.rrule().equals("FREQ=YEARLY")&&event.start==Instant.parse("2026-11-05T00:00:00Z").toEpochMilli(),"All-day UTC calendar semantics");
   boolean mixed=false; try { LifeActions.action(new AgentPlan(List.of(new AgentPlan.Action("log_activity",new JSONObject()),new AgentPlan.Action("create_task",new JSONObject())),"",List.of())); } catch(IllegalArgumentException e) { mixed=true; } check(mixed,"Mixed life and reminder transaction rejected"); check(LifeRequests.direct("night check-in")!=null,"Offline navigation"); ToolCatalog.schema(); passed.add("Calendar recurrence validation and independent agent tool contracts");
   String official="https://in.bookmyshow.com/events/example/123"; JSONArray suggestions=new JSONArray().put(new JSONObject().put("url",official).put("title","TEST event").put("reason","Interest match")); check(EventDiscovery.verified(suggestions,new JSONObject().put("output",new JSONArray())).length()==0,"Model-only event rejected");
   JSONObject completed=new JSONObject().put("output",new JSONArray().put(new JSONObject().put("type","web_search_call").put("action",new JSONObject().put("sources",new JSONArray().put(new JSONObject().put("url",official)))))); check(EventDiscovery.verified(suggestions,completed).length()==1,"Source-backed official event accepted"); check(!EventDiscovery.allowedUrl("https://in.bookmyshow.com.evil.test/event")&&!EventDiscovery.allowedUrl("https://evil@in.bookmyshow.com/event"),"Spoofed source denied"); passed.add("Official event source verification and fabricated listing rejection");
   calendar(c,event); passed.add("Real Calendar Provider event, yearly recurrence, reminder and retry deduplication");
   return passed;
  } finally { c.deleteSharedPreferences(pref); }
 }
 private static void calendar(Context c,CalendarEventSpec event) throws Exception {
  check(new DeviceCalendar(c).allowed(),"Grant emulator calendar permissions for provider verification");
  var prefs=c.getSharedPreferences("life_calendar",0); boolean had=prefs.contains("calendar_id"); long old=prefs.getLong("calendar_id",-1),calendar=-1; Uri inserted=null;
  try {
   Uri sync=CalendarContract.Calendars.CONTENT_URI.buildUpon().appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER,"true").appendQueryParameter("account_name","simplify_test").appendQueryParameter("account_type",CalendarContract.ACCOUNT_TYPE_LOCAL).build(); ContentValues values=new ContentValues(); values.put("account_name","simplify_test"); values.put("account_type",CalendarContract.ACCOUNT_TYPE_LOCAL); values.put("name","simplify_test"); values.put("calendar_displayName","Simplify TEST"); values.put("calendar_color",0xff336655); values.put("calendar_access_level",700); values.put("ownerAccount","simplify_test"); values.put("calendar_timezone","Asia/Kolkata"); values.put("visible",1); values.put("sync_events",1); values.put("allowedReminders","1"); inserted=c.getContentResolver().insert(sync,values); calendar=ContentUris.parseId(inserted); new DeviceCalendar(c).select(calendar);
   String id=UUID.randomUUID().toString(); DeviceCalendar provider=new DeviceCalendar(c); provider.create(id,event); check(provider.create(id,event).contains("already"),"Retry deduplicates event");
   try(Cursor cursor=c.getContentResolver().query(CalendarContract.Events.CONTENT_URI,new String[]{"_id","rrule","duration","allDay"},"calendar_id=? AND deleted=0",new String[]{Long.toString(calendar)},null)) { check(cursor!=null&&cursor.getCount()==1&&cursor.moveToFirst(),"Exactly one event"); long eid=cursor.getLong(0); check(cursor.getString(1).equals("FREQ=YEARLY")&&cursor.getString(2).equals("P1D")&&cursor.getInt(3)==1,"Native recurrence saved"); try(Cursor reminders=c.getContentResolver().query(CalendarContract.Reminders.CONTENT_URI,new String[]{"minutes"},"event_id=?",new String[]{Long.toString(eid)},null)) { check(reminders!=null&&reminders.moveToFirst()&&reminders.getInt(0)==1440,"Native reminder saved"); } }
   check(provider.upcoming(Instant.parse("2026-11-04T00:00:00Z"),Instant.parse("2026-11-07T00:00:00Z")).length()>0,"Calendar instances expansion readable");
  } finally { if(inserted!=null) c.getContentResolver().delete(inserted,null,null); if(had) prefs.edit().putLong("calendar_id",old).commit(); else prefs.edit().remove("calendar_id").commit(); }
 }
}
