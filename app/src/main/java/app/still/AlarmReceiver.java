package app.still;
import android.content.*;

public final class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        int id=i.getIntExtra("id",-1); TaskStore store=new TaskStore(c); Task t=store.get(id); if(t==null) return;
        String action=i.getAction();
        if(AlarmEngine.DONE.equals(action)||AlarmEngine.SNOOZE.equals(action)) {
            AlarmEngine.finish(c,id,AlarmEngine.SNOOZE.equals(action)); AlarmEngine.refreshService(c); return;
        }
        if(!AlarmEngine.FIRE.equals(action)||(!t.state.equals("scheduled")&&!t.state.equals("ringing"))) return;
        // Ignore stale delivery after a snooze/reschedule.
        if(t.state.equals("scheduled")&&t.due>System.currentTimeMillis()+2000) { AlarmEngine.schedule(c,t); return; }
        t.state="ringing"; store.put(t); AlarmEngine.schedule(c,t);
        AlarmEngine.refreshService(c);
    }
}
