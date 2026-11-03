package app.still;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.List;

public final class AlarmActivity extends ThemedActivity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable refresh=new Runnable() { public void run() { render(); handler.postDelayed(this,1500); } };
    @Override public void onCreate(Bundle b) { super.onCreate(b); setShowWhenLocked(true); setTurnScreenOn(true); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }
    @Override protected void onResume() { super.onResume(); refresh.run(); }
    @Override protected void onPause() { handler.removeCallbacksAndMessages(null); super.onPause(); }
    private int shown=-1,count=-1;
    private void render() {
        List<Task> tasks=AlarmEngine.ringing(this); if(tasks.isEmpty()) { finish(); return; }
        Task t=tasks.get(0); if(shown==t.id&&count==tasks.size()) return; shown=t.id; count=tasks.size();
        LinearLayout root=Ui.screen(this);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(Ui.title(this,"simplify.",28,Ui.colors(this).ink)); root.addView(Ui.space(this,40));
        LinearLayout badge=Ui.row(this); badge.addView(Ui.icon(this,"clock",Ui.colors(this).accentText,null)); badge.addView(Ui.title(this,"A MOMENT FOR THIS",11,Ui.colors(this).accentText)); root.addView(badge);
        root.addView(Ui.title(this,t.title,34,Ui.colors(this).ink)); root.addView(Ui.space(this,12));
        root.addView(Ui.text(this,"Right on time. Take it from here.",17,Ui.colors(this).muted));
        root.addView(Ui.text(this,tasks.size()>1?(tasks.size()-1)+" more reminders are waiting.":"Your alarm will ring until you mark it done or snooze.",14,Ui.colors(this).muted)); root.addView(Ui.space(this,32));
        root.addView(Ui.button(this,"✓   Mark as done",()->act(t.id,false)));
        root.addView(Ui.secondary(this,"A little later · "+app.still.agent.AndroidAgentRepository.snoozeMinutes(this)+" min",()->act(t.id,true)));
        TextView open=Ui.text(this,"Open Simplify",15,Ui.colors(this).accentText); open.setMinHeight(Ui.dp(this,48)); open.setGravity(Gravity.CENTER); open.setBackground(Ui.surface(this,android.graphics.Color.TRANSPARENT,18,false));
        open.setOnClickListener(v->{ startActivity(new Intent(this,MainActivity.class)); finish(); }); root.addView(open); Ui.appear(root);
    }
    private void act(int id,boolean snooze) { AlarmEngine.finish(this,id,snooze); AlarmEngine.refreshService(this); shown=-1; render(); }
}
