package app.still.life;

import android.app.*;
import android.content.*;
import android.net.Uri;
import app.still.*;
import java.time.*;
import java.util.*;

/** Gentle check-in notifications, separate from persistent reminder-alarm audio. */
public final class RoutineReceiver extends BroadcastReceiver {
    public static final String CHANNEL="life_checkins_v1";
    public static void restore(Context context) {
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Check-ins and life reviews",NotificationManager.IMPORTANCE_DEFAULT); channel.setDescription("Morning, night and weekly check-ins; optional social goal nudges."); context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        var config=new LifeStore(context).config(); AlarmManager manager=context.getSystemService(AlarmManager.class);
        for(String kind:List.of("morning","night","weekly","social")) {
            PendingIntent intent=pending(context,kind); manager.cancel(intent);
            if(!(kind.equals("social")?config.optBoolean("social_goal",false):config.optBoolean(kind+"_enabled",true))||!manager.canScheduleExactAlarms()) continue;
            try { manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,RoutineSchedule.next(kind.equals("social")?"morning":kind,config,ZonedDateTime.now()).toInstant().toEpochMilli(),intent); } catch(SecurityException ignored) {}
        }
    }
    private static PendingIntent pending(Context c,String kind) { return PendingIntent.getBroadcast(c,0,new Intent(c,RoutineReceiver.class).setData(Uri.parse("simplify://routine/"+kind)).putExtra("kind",kind),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE); }
    @Override public void onReceive(Context context,Intent intent) {
        String kind=intent.getStringExtra("kind"); if(!List.of("morning","night","weekly","social").contains(kind==null?"":kind)) return;
        restore(context); var store=new LifeStore(context); var config=store.config(); if(!(kind.equals("social")?config.optBoolean("social_goal",false):config.optBoolean(kind+"_enabled",true))||!AlarmEngine.notifications(context)) return;
        String occurrence=kind+":"+LocalDate.now(); var delivered=context.getSharedPreferences("life_notifications",0); if(delivered.contains(occurrence)) return;
        if(!kind.equals("social")) {
        Intent open=new Intent(context,LifeActivity.class).putExtra("mode",kind).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent tap=PendingIntent.getActivity(context,kind.hashCode(),open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        String title=kind.equals("morning")?"What’s on your mind today?":kind.equals("night")?"A moment to look back on today":"Your weekly review is ready";
        String text=kind.equals("morning")?"Review today’s calendar, your plans and anything you want a reminder for.":kind.equals("night")?"Record your day, physical activity and any social time.":new LifeAudit(store.read(),ZonedDateTime.now()).summary();
        Notification note=new Notification.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(tap).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();
        context.getSystemService(NotificationManager.class).notify(12000+kind.hashCode(),note); delivered.edit().putBoolean(occurrence,true).apply();
        }
        LifeAudit audit=new LifeAudit(store.read(),ZonedDateTime.now()); long last=delivered.getLong("last_social_nudge",0);
        if(audit.socialDue&&System.currentTimeMillis()-last>config.optInt("social_cooldown_days",7)*86400000L) {
            PendingIntent social=PendingIntent.getActivity(context,11999,new Intent(context,LifeActivity.class).putExtra("mode","social"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            context.getSystemService(NotificationManager.class).notify(11999,new Notification.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle("Make room for a little connection").setContentText("No social activity has been logged for "+audit.daysSinceSocial+" days. Review local events or record something you attended.").setContentIntent(social).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build()); delivered.edit().putLong("last_social_nudge",System.currentTimeMillis()).apply();
        }
    }
}
