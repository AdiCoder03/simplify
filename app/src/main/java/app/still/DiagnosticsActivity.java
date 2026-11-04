package app.still;
import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.widget.*;
import app.simplify.diagnostics.FailureLog;
import org.json.*;
import java.time.*;
import java.util.concurrent.*;

/** Deliberately opened, redacted local diagnostics; never a home attention feed. */
public final class DiagnosticsActivity extends ThemedActivity {
    private final ExecutorService worker=app.simplify.diagnostics.DiagnosticExecutors.single("DiagnosticsActivity");private JSONObject snapshot;private int end=-1;
    @Override public void onCreate(Bundle state){super.onCreate(state);load();}
    private void load(){LinearLayout root=header();root.addView(Ui.text(this,"Loading local diagnostics…",14,Ui.colors(this).muted));worker.submit(()->{JSONObject data=FailureLog.read(this);runOnUiThread(()->{if(!isDestroyed()){snapshot=data;end=data.optJSONArray("events").length();render();}});});}
    private LinearLayout header(){LinearLayout root=Ui.screen(this),row=Ui.row(this);android.view.View back=Ui.icon(this,"close",Ui.colors(this).ink,this::finish);back.setContentDescription("Back");row.addView(back);row.addView(Ui.title(this,"Diagnostics",26,Ui.colors(this).ink));root.addView(row);root.addView(Ui.space(this,12));return root;}
    private void render(){try{
        LinearLayout root=header();root.addView(Ui.text(this,"Local failure metadata · up to 200 events for 14 days. No raw conversations, tokens, photos or exception messages.",14,Ui.colors(this).muted));
        if(snapshot.optBoolean("persistence_failed"))root.addView(Ui.text(this,"Some diagnostic metadata is only in memory because storage was unavailable.",14,Ui.colors(this).onWarning));
        JSONArray events=snapshot.getJSONArray("events"),page=new JSONArray();int start=Math.max(0,end-30);for(int i=start;i<end;i++)page.put(events.get(i));
        JSONObject share=new JSONObject().put("version",1).put("events",page).put("dropped",snapshot.optInt("dropped")).put("persistence_failed",snapshot.optBoolean("persistence_failed"));
        if(page.length()==0)root.addView(Ui.text(this,"No failures are recorded here.",16,Ui.colors(this).ink));
        for(int i=page.length()-1;i>=0;i--){JSONObject event=page.getJSONObject(i);LinearLayout card=Ui.card(this,root);card.addView(Ui.title(this,event.optString("component")+" · "+event.optString("operation"),16,Ui.colors(this).ink));card.addView(Ui.text(this,Instant.ofEpochMilli(event.optLong("at")).atZone(ZoneId.systemDefault()).toLocalDateTime().toString()+"\n"+event.optString("code")+" · "+event.optString("exception_type"),13,Ui.colors(this).muted));TextView id=Ui.text(this,"Failure "+event.optString("id"),11,Ui.colors(this).muted);id.setTextIsSelectable(true);card.addView(id);}
        if(start>0)root.addView(Ui.secondary(this,"Older events",()->{end=start;render();}));if(end<events.length())root.addView(Ui.secondary(this,"Newest events",()->{end=events.length();render();}));
        root.addView(Ui.secondary(this,"Copy this page",()->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Simplify diagnostics",share.toString()));Toast.makeText(this,"Copied redacted diagnostics.",Toast.LENGTH_SHORT).show();}));
        root.addView(Ui.secondary(this,"Share this page",()->{try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,share.toString()),"Share redacted diagnostics"));}catch(Exception failure){FailureLog.capture("diagnostics_ui","share",failure);Toast.makeText(this,"Sharing is unavailable. You can copy this page.",Toast.LENGTH_LONG).show();}}));
        root.addView(Ui.secondary(this,"Refresh",this::load));root.addView(Ui.secondary(this,"Clear local diagnostics",()->new AlertDialog.Builder(this).setTitle("Clear local diagnostics?").setMessage("This removes this app’s failure log, not your notes or reminders.").setPositiveButton("Clear",(dialog,which)->worker.submit(()->{boolean cleared=FailureLog.clear(this);runOnUiThread(()->{if(!isDestroyed()){if(cleared)load();else Toast.makeText(this,"Stored diagnostics could not be cleared. Please try again.",Toast.LENGTH_LONG).show();}});})).setNegativeButton("Cancel",null).show()));
    }catch(Exception failure){FailureLog.capture("diagnostics_ui","render",failure);Toast.makeText(this,"Could not show diagnostics. Your records are unchanged.",Toast.LENGTH_LONG).show();}}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
