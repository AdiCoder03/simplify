package app.still.life;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import org.json.*;
import java.time.*;
import java.util.*;

/** Calendar Provider adapter. The user grants access and may choose the calendar once in Life settings. */
public final class DeviceCalendar {
    private final Context context;
    public DeviceCalendar(Context context) { this.context=context; }
    public boolean allowed() { return context.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED&&context.checkSelfPermission(Manifest.permission.WRITE_CALENDAR)==PackageManager.PERMISSION_GRANTED; }
    public List<String[]> calendars() {
        if(!allowed()) return List.of(); List<String[]> out=new ArrayList<>();
        try(Cursor c=context.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,new String[]{"_id","calendar_displayName","isPrimary"},"visible=1 AND calendar_access_level>=500",null,null)) { if(c!=null) while(c.moveToNext()) out.add(new String[]{c.getString(0),c.getString(1),c.isNull(2)?"0":c.getString(2)}); } return out;
    }
    public long selected() {
        List<String[]> calendars=calendars(); long selected=context.getSharedPreferences("life_calendar",0).getLong("calendar_id",-1); for(String[] c:calendars) if(Long.parseLong(c[0])==selected) return selected;
        if(calendars.isEmpty()) throw new IllegalStateException("No writable calendar is available. Add an account/calendar in your calendar app.");
        for(String[] c:calendars) if(c[2].equals("1")) return Long.parseLong(c[0]); return Long.parseLong(calendars.get(0)[0]);
    }
    public void select(long id) { if(calendars().stream().noneMatch(c->Long.parseLong(c[0])==id)) throw new IllegalArgumentException("That calendar cannot be used."); context.getSharedPreferences("life_calendar",0).edit().putLong("calendar_id",id).apply(); }
    public String create(String requestId,CalendarEventSpec event) {
        UUID.fromString(requestId); if(!allowed()) throw new IllegalStateException("Calendar access is needed. Open Life & calendar in settings, grant access, then retry. No event was added.");
        String marker="simplify://calendar/request/"+requestId; Uri existing=null;
        try(Cursor c=context.getContentResolver().query(CalendarContract.Events.CONTENT_URI,new String[]{"_id"},"customAppPackage=? AND customAppUri=? AND deleted=0",new String[]{context.getPackageName(),marker},null)) { if(c!=null&&c.moveToFirst()) existing=ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI,c.getLong(0)); }
        if(existing!=null) return "This calendar event was already added; no duplicate was created.";
        ContentValues values=new ContentValues(); values.put(CalendarContract.Events.CALENDAR_ID,selected()); values.put(CalendarContract.Events.TITLE,event.title); values.put(CalendarContract.Events.DESCRIPTION,event.description); values.put(CalendarContract.Events.EVENT_LOCATION,event.location); values.put(CalendarContract.Events.DTSTART,event.start); values.put(CalendarContract.Events.EVENT_TIMEZONE,event.timezone); values.put(CalendarContract.Events.ALL_DAY,event.allDay?1:0); values.put(CalendarContract.Events.CUSTOM_APP_PACKAGE,context.getPackageName()); values.put(CalendarContract.Events.CUSTOM_APP_URI,marker);
        if(event.rrule().isEmpty()) values.put(CalendarContract.Events.DTEND,event.end); else { values.put(CalendarContract.Events.RRULE,event.rrule()); values.put(CalendarContract.Events.DURATION,event.allDay?"P"+((event.end-event.start)/86400000)+"D":"PT"+((event.end-event.start)/1000)+"S"); }
        values.put(CalendarContract.Events.HAS_ALARM,1);
        ArrayList<ContentProviderOperation> changes=new ArrayList<>(); changes.add(ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(values).build());
        changes.add(ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI).withValueBackReference(CalendarContract.Reminders.EVENT_ID,0).withValue(CalendarContract.Reminders.MINUTES,event.reminderMinutes).withValue(CalendarContract.Reminders.METHOD,CalendarContract.Reminders.METHOD_ALERT).build());
        try { ContentProviderResult[] result=context.getContentResolver().applyBatch(CalendarContract.AUTHORITY,changes); if(result.length!=2||result[0].uri==null) throw new IllegalStateException("The calendar did not confirm the event."); }
        catch(android.os.RemoteException|OperationApplicationException e) {app.simplify.diagnostics.FailureLog.capture("DeviceCalendar","catch_1",e); throw new IllegalStateException("Calendar save was not confirmed. Retry safely; the request will be checked for duplicates."); }
        return "Added to your calendar: "+event.title+(event.recurrence.equals("none")?"":" · repeats "+event.recurrence)+"\n"+Instant.ofEpochMilli(event.start).atZone(event.allDay?ZoneOffset.UTC:ZoneId.of(event.timezone)).toLocalDate()+"\nYour calendar app controls event notifications.";
    }
    public JSONArray upcoming(Instant start,Instant end) {
        JSONArray events=new JSONArray(); if(!allowed()) return events;
        Uri.Builder uri=CalendarContract.Instances.CONTENT_URI.buildUpon(); ContentUris.appendId(uri,start.toEpochMilli()); ContentUris.appendId(uri,end.toEpochMilli());
        try(Cursor c=context.getContentResolver().query(uri.build(),new String[]{"event_id","title","begin","end","eventLocation","allDay"},"visible=1",null,"begin ASC")) {
            if(c!=null) while(c.moveToNext()&&events.length()<40) events.put(new JSONObject().put("id",c.getLong(0)).put("title",c.getString(1)).put("start_at",Instant.ofEpochMilli(c.getLong(2)).toString()).put("end_at",Instant.ofEpochMilli(c.getLong(3)).toString()).put("location",c.getString(4)).put("all_day",c.getInt(5)==1));
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("DeviceCalendar","catch_2",e); throw new IllegalStateException(e); } return events;
    }
}
