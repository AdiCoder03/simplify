package app.still;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.os.Build;
import java.time.*;
import java.util.*;

public final class AlarmEngine {
    public static final String CHANNEL="reminders_v1";
    public static final String FIRE="app.still.FIRE",DONE="app.still.DONE",SNOOZE="app.still.SNOOZE";
    public static void channels(Context c) {
        NotificationChannel ch=new NotificationChannel(CHANNEL,"Reminder alarms",NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Persistent reminders. Alarm audio is played separately while a reminder is active.");
        ch.setSound(null,null); ch.enableVibration(false);
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
    public static boolean canSchedule(Context c) { return c.getSystemService(AlarmManager.class).canScheduleExactAlarms(); }
    public static boolean notifications(Context c) {
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=nm.getNotificationChannel(CHANNEL);
        return nm.areNotificationsEnabled()&&(Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==PackageManager.PERMISSION_GRANTED)
            &&(ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }
    static PendingIntent pending(Context c,int id,String action) {
        Intent i=new Intent(c,AlarmReceiver.class).setAction(action).putExtra("id",id);
        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    public static boolean schedule(Context c,Task t) {
        if(t.due<=0||(!t.state.equals("scheduled")&&!t.state.equals("ringing"))) return false;
        if(!canSchedule(c)||!notifications(c)){app.simplify.diagnostics.FailureLog.signal("AlarmEngine","schedule","permission_unavailable",null,"");return false;}
        long when=t.state.equals("ringing")?System.currentTimeMillis()+120_000:Math.max(t.due,System.currentTimeMillis()+1500);
        PendingIntent show=PendingIntent.getActivity(c,t.id,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try {
            c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(when,show),pending(c,t.id,FIRE)); return true;
        } catch(SecurityException e) {app.simplify.diagnostics.FailureLog.capture("AlarmEngine","catch_1",e); return false; }
    }
    public static void cancel(Context c,int id) { c.getSystemService(AlarmManager.class).cancel(pending(c,id,FIRE)); }
    public static void restore(Context c) {
        channels(c);
        app.still.life.RoutineReceiver.restore(c);
        app.still.updates.ReviewReceiver.restore(c);
        try { var life=new app.still.life.LifeStore(c);if(life.config().optBoolean("monthly_enabled",true))new app.still.coach.CoachStore(c).review(java.time.ZonedDateTime.now(),life.read().optJSONArray("moods"),false); } catch(RuntimeException ignored) {app.simplify.diagnostics.FailureLog.capture("AlarmEngine","catch_2",ignored);}
        for(Task t:new TaskStore(c).all()) schedule(c,t);
    }
    public static List<Task> ringing(Context c) {
        List<Task> result=new ArrayList<>(); for(Task t:new TaskStore(c).all()) if(t.state.equals("ringing")) result.add(t); return result;
    }
    public static void finish(Context c,int id,boolean snooze) {
        TaskStore store=new TaskStore(c); Task t=store.get(id); if(t==null||t.state.equals("deleted")||t.state.equals("done")) return;
        try { new app.still.coach.CoachStore(c).event(snooze?"snoozed":"completed"); } catch(RuntimeException ignored) {app.simplify.diagnostics.FailureLog.capture("AlarmEngine","catch_3",ignored);}
        cancel(c,id);
        if(snooze) { t.due=System.currentTimeMillis()+app.still.agent.AndroidAgentRepository.snoozeMinutes(c)*60_000L; t.state="scheduled"; }
        else if(t.daily) {
            ZonedDateTime now=ZonedDateTime.now(); ZonedDateTime next=now.withHour(t.dailyHour).withMinute(t.dailyMinute).withSecond(0).withNano(0);
            long after=Math.max(System.currentTimeMillis(),t.due);
            while(next.toInstant().toEpochMilli()<=after) next=next.plusDays(1);
            t.due=next.toInstant().toEpochMilli(); t.state="scheduled";
        } else t.state="done";
        store.put(t); schedule(c,t);
    }
    public static void refreshService(Context c) {
        if(ringing(c).isEmpty()) c.stopService(new Intent(c,AlarmService.class));
        else c.startForegroundService(new Intent(c,AlarmService.class));
    }
}
