package app.still;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;
import java.time.*;
import java.util.*;

/** Runs only against disposable emulator data. No third-party test framework required. */
public final class SimplifyInstrumentation extends Instrumentation {
    private final List<Integer> created=new ArrayList<>();
    private final List<String> passed=new ArrayList<>();
    private Context context;
    private boolean phoneSafe,livePlanning,liveWeb;
    @Override public void onCreate(Bundle args) { super.onCreate(args); phoneSafe=args!=null&&"true".equals(args.getString("phoneSafe")); livePlanning=args!=null&&"true".equals(args.getString("livePlanning"));liveWeb=args!=null&&"true".equals(args.getString("liveWeb")); start(); }
    private void main(Runnable action) {
        final Throwable[] failure={null};
        runOnMainSync(()->{ try { action.run(); } catch(Throwable t) { failure[0]=t; } });
        if(failure[0]!=null) throw new AssertionError(failure[0]);
    }
    private void check(boolean value,String label) { if(!value) throw new AssertionError(label); }
    private Task create(String title,long due,boolean daily) { Task t=new TaskStore(context).add("TEST · "+title,due,daily); created.add(t.id); return t; }
    private void pass(String label) { passed.add(label); Bundle b=new Bundle(); b.putString("stream","PASS: "+label+"\n"); sendStatus(0,b); }
    @Override public void onStart() {
        context=getTargetContext(); Bundle result=new Bundle(); int resultCode=Activity.RESULT_OK;
        try {
            if(liveWeb){for(String label:LiveWebChecks.run(this))pass(label);result.putString("stream","\n"+passed.size()+" live public web groups passed. No personal location/context sent.\n");finish(Activity.RESULT_OK,result);return;}
            if(livePlanning){for(String label:LivePlanningChecks.run(this))pass(label);result.putString("stream","\n"+passed.size()+" live synthetic planning groups passed. No personal context sent.\n");finish(Activity.RESULT_OK,result);return;}
            if(phoneSafe){ for(String label:WebSearchChecks.run(this))pass(label); for(String label:DomainRepairChecks.run(this))pass(label); for(String label:ExternalAccessChecks.runPhoneSafe(this)) pass(label); for(String label:TestActivities.regression(this)) pass(label); for(String label:ComposerChecks.run(this)) pass(label); result.putString("stream","\n"+passed.size()+" phone-safe integration groups passed.\n"); finish(Activity.RESULT_OK,result); return; }
            main(()->{
                for(Task old:new TaskStore(context).all()) if(old.title.startsWith("TEST · ")) { AlarmEngine.cancel(context,old.id); new TaskStore(context).delete(old.id); }
                AlarmEngine.refreshService(context);
                AlarmEngine.channels(context);
                check(AlarmEngine.canSchedule(context),"Exact alarm permission must be enabled for this test");
                check(AlarmEngine.notifications(context),"Notifications must be enabled for this test");
                Task t=create("durable inbox",0,false);
                check(new TaskStore(context).get(t.id).title.equals(t.title),"Storage round trip");
                check(!AlarmEngine.schedule(context,t),"Inbox must never be scheduled");
            }); pass("Persistent storage and unscheduled inbox");
            final int[] alarm={0};
            main(()->{ Task t=create("automatic delivery",System.currentTimeMillis()+4000,false); alarm[0]=t.id; check(AlarmEngine.schedule(context,t),"Schedule exact alarm"); });
            long deadline=System.currentTimeMillis()+20000;
            while(System.currentTimeMillis()<deadline&&!new TaskStore(context).get(alarm[0]).state.equals("ringing")) Thread.sleep(250);
            Thread.sleep(1250); // Allow the asynchronous audio-focus grant and player startup.
            main(()->{
                check(new TaskStore(context).get(alarm[0]).state.equals("ringing"),"Alarm must fire");
                ActivityManager manager=context.getSystemService(ActivityManager.class);
                check(manager.getRunningServices(100).stream().anyMatch(s->s.service.getClassName().equals(AlarmService.class.getName())&&s.foreground),"Foreground alarm service running");
                check(context.getSharedPreferences("settings",Context.MODE_PRIVATE).getString("audio_error","").isEmpty(),"Alarm audio must obtain focus and start without an error");
            }); pass("Real AlarmManager delivery and foreground alarm service");
            main(()->{
                AlarmEngine.finish(context,alarm[0],true); AlarmEngine.refreshService(context);
                Task t=new TaskStore(context).get(alarm[0]);
                check(t.state.equals("scheduled"),"Snoozed state");
                check(Math.abs(t.due-System.currentTimeMillis()-600000)<3000,"Ten minute snooze");
                AlarmEngine.finish(context,t.id,false); check(new TaskStore(context).get(t.id).state.equals("done"),"Completion state");
            }); pass("Snooze and completion");
            main(()->{
                Task t=create("daily anchor",System.currentTimeMillis()+3600000,true);
                int hour=t.dailyHour,minute=t.dailyMinute;
                AlarmEngine.finish(context,t.id,true); Task snoozed=new TaskStore(context).get(t.id);
                check(snoozed.dailyHour==hour&&snoozed.dailyMinute==minute,"Preserve daily anchor after snooze");
                AlarmEngine.finish(context,t.id,false); Task next=new TaskStore(context).get(t.id);
                ZonedDateTime time=Instant.ofEpochMilli(next.due).atZone(ZoneId.systemDefault());
                check(time.getHour()==hour&&time.getMinute()==minute&&next.state.equals("scheduled"),"Next daily occurrence");
            }); pass("Daily recurrence preserves local time");
            main(()->{
                Task a=create("overlap A",System.currentTimeMillis(),false),b=create("overlap B",System.currentTimeMillis(),false);
                a.state="ringing"; b.state="ringing"; new TaskStore(context).put(a); new TaskStore(context).put(b);
                AlarmEngine.finish(context,a.id,false);
                check(AlarmEngine.ringing(context).stream().anyMatch(t->t.id==b.id),"Second simultaneous reminder retained");
                AlarmEngine.finish(context,b.id,false);
                Task future=create("restore",System.currentTimeMillis()+600000,false);
                AlarmEngine.cancel(context,future.id); AlarmEngine.restore(context);
                check(AlarmEngine.canSchedule(context),"Restore permission intact");
                check(!new TaskStore(context).get(future.id).state.equals("done"),"Restore retains reminder");
            }); pass("Overlapping reminders and restore path");
            for(String label:AgentChecks.run(context)) pass(label); for(String label:WebSearchChecks.run(this))pass(label);
            for(String label:CaptureChecks.run(this)) pass(label);
            pass(ThemeChecks.run(this));
            for(String label:CompanionChecks.run(this)) pass(label); for(String label:DomainRepairChecks.run(this))pass(label);
            for(String label:LifeChecks.run(this)) pass(label);
            pass(LifeUiChecks.run(this));
            for(String label:HomeChecks.run(this)) pass(label); for(String label:ComposerChecks.run(this)) pass(label);
            for(String label:CoachChecks.run(this)) pass(label);
            for(String label:ExternalAccessChecks.run(this)) pass(label);
            result.putString("stream","\n"+passed.size()+" integration groups passed.\n");
        } catch(Throwable t) {
            app.simplify.diagnostics.FailureLog.capture("verification",livePlanning||liveWeb?"live_planning":"integration",t);result.putString("stream",livePlanning||liveWeb?"\nFAILED: live synthetic planning · "+t.getClass().getSimpleName()+(t instanceof app.still.auth.HttpsTransport.ServiceException?" · HTTP "+((app.still.auth.HttpsTransport.ServiceException)t).status:"")+"\n":"\nFAILED: "+t+"\n"); resultCode=Activity.RESULT_CANCELED;
        } finally {
            main(()->{ for(int id:created) { AlarmEngine.cancel(context,id); new TaskStore(context).delete(id); } AlarmEngine.refreshService(context); });
        }
        finish(resultCode,result);
    }
}
