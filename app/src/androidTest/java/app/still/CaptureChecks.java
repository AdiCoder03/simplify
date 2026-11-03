package app.still;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.speech.RecognizerIntent;
import android.widget.*;
import java.util.*;

/** Widget routing, RemoteViews and synthetic speech; never uses microphone or a real account. */
final class CaptureChecks {
    private static void check(boolean value,String text) { if(!value) throw new AssertionError(text); }
    static List<String> run(Instrumentation instrumentation) throws Exception {
        Context context=instrumentation.getTargetContext(); List<String> passed=new ArrayList<>();
        check(!CapturePreferences.useAgent(false,false)&&!CapturePreferences.useAgent(false,true),"Unconnected home always manual");
        check(CapturePreferences.useAgent(true,false)&&!CapturePreferences.useAgent(true,true),"Connected home honors manual override");
        check(CapturePreferences.voiceIntent(context,true).getComponent().getClassName().equals(AssistantActivity.class.getName()),"Connected widget opens agent");
        check(CapturePreferences.voiceIntent(context,false).getComponent().getClassName().equals(MainActivity.class.getName()),"Disconnected widget opens manual capture");
        boolean provider=AppWidgetManager.getInstance(context).getInstalledProviders().stream().anyMatch(p->p.provider.getClassName().equals(VoiceWidget.class.getName())&&p.updatePeriodMillis==0&&p.previewLayout!=0);
        check(provider,"Widget registered with preview and no periodic polling");
        instrumentation.runOnMainSync(()->{ var view=VoiceWidget.views(context).apply(context,new FrameLayout(context)); check(view.findViewById(R.id.widget_surface).hasOnClickListeners(),"RemoteViews binds tap action"); });
        passed.add("Agent/manual routing and registered clickable widget RemoteViews");

        Task removed=new TaskStore(context).add("TEST · removed alarm",System.currentTimeMillis()+60000,false);
        removed.state="deleted"; new TaskStore(context).put(removed);
        check(!AlarmEngine.schedule(context,removed),"Removed reminder is never rearmed by restore");
        AlarmEngine.finish(context,removed.id,true);
        check(new TaskStore(context).get(removed.id).state.equals("deleted"),"Old notification action cannot revive removed reminder");

        check(!CapturePreferences.connected(context),"Run voice fixtures only on an emulator without a live account");
        String phrase="TEST · widget voice in 20 minutes";
        Intent result=new Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS,new ArrayList<>(List.of(phrase)));
        Instrumentation.ActivityMonitor speech=instrumentation.addMonitor(new IntentFilter(RecognizerIntent.ACTION_RECOGNIZE_SPEECH),new Instrumentation.ActivityResult(Activity.RESULT_OK,result),true);
        Activity manual=null,agent=null;
        try {
            int before=new TaskStore(context).all().size();
            manual=instrumentation.startActivitySync(new Intent(context,MainActivity.class).setAction(CapturePreferences.VOICE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            instrumentation.waitForIdleSync();
            check(speech.getHits()==1,"Manual widget starts speech once");
            check(new TaskStore(context).all().size()==before,"Manual widget leaves spoken reminder for review");
            Activity close=manual; instrumentation.runOnMainSync(close::finish);
            agent=instrumentation.startActivitySync(new Intent(context,AssistantActivity.class).setAction(CapturePreferences.VOICE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            long deadline=System.currentTimeMillis()+8000;
            while(System.currentTimeMillis()<deadline&&new TaskStore(context).all().stream().noneMatch(t->t.title.equals("TEST · widget voice"))) Thread.sleep(50);
            check(speech.getHits()==2,"Agent voice starts once per widget action");
            check(new TaskStore(context).all().stream().filter(t->t.title.equals("TEST · widget voice")).count()==1,"Finished widget speech submits exactly once");
            passed.add("Synthetic widget speech: manual review and single agent submission");
        } finally {
            instrumentation.removeMonitor(speech);
            Activity close=agent!=null?agent:manual; if(close!=null) instrumentation.runOnMainSync(close::finish);
            instrumentation.runOnMainSync(()->{
                for(Task task:new TaskStore(context).all()) if(task.id==removed.id||task.title.equals("TEST · widget voice")) { AlarmEngine.cancel(context,task.id); new TaskStore(context).delete(task.id); }
                AlarmEngine.refreshService(context);
            });
        }
        return passed;
    }
}
