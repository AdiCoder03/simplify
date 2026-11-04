package app.still;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import app.still.life.*;
import java.time.*;
import java.util.*;
public final class LifeUiChecks {
 private static void check(boolean b,String m) { if(!b) throw new AssertionError(m); }
 private static View find(View v,String label) { if(label.contentEquals(v.getContentDescription()==null?"":v.getContentDescription())||v instanceof TextView&&!(v instanceof EditText)&&((TextView)v).getText().toString().equals(label)&&!Set.of("Your day","Your plans","Physical activity minutes today (optional)").contains(label)) return v; if(v instanceof ViewGroup) { ViewGroup group=(ViewGroup)v; for(int i=0;i<group.getChildCount();i++) { View found=find(group.getChildAt(i),label); if(found!=null) return found; } } return null; }
 public static String run(Instrumentation r) throws Exception {
  Context c=r.getTargetContext(); var prefs=c.getSharedPreferences("life_journal",0); String before=prefs.getString("state",null); LifeActivity activity=null;
  try {
   new LifeStore(c).change(UUID.randomUUID().toString(),s->{ s.getJSONObject("config").put("profile_learning",false); return "fixture"; });
   String date=LocalDate.now().toString();
   new LifeStore(c).change(UUID.randomUUID().toString(),s->{s.getJSONArray("activities").put(new org.json.JSONObject().put("id","night:"+date).put("date",date).put("minutes",35).put("source","night_total").put("label","Earlier total"));s.getJSONArray("social").put(new org.json.JSONObject().put("id","night-social:"+date).put("date",date).put("label","Earlier social log").put("feedback","Enjoyed it").put("rating",1));return "legacy fixture";});
   activity=(LifeActivity)r.startActivitySync(new Intent(c,LifeActivity.class).putExtra("mode","night").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); r.waitForIdleSync(); LifeActivity a=activity;
   r.runOnMainSync(()->{View root=a.getWindow().getDecorView();EditText note=(EditText)find(root,"Your day");check(note!=null,"One narrative night input");check(find(root,"Physical activity minutes today (optional)")==null&&find(root,"I did something social today")==null&&find(root,"A little reflection (optional)")==null,"No category forms, switches or optional badges");check(find(root,"Speak your night check-in")!=null,"Speech remains accessible");note.setText("TEST evening walk");find(root,"Save check-in").performClick();note.setText("TEST evening walk and time with friends");find(root,"Save check-in").performClick();});
   var logs=new LifeStore(c).read().getJSONArray("activities");int count=0;for(int i=0;i<logs.length();i++)if(logs.getJSONObject(i).optString("id").equals("night:"+date)){count++;check(logs.getJSONObject(i).getInt("minutes")==35,"Narrative edit preserves earlier measured total");}check(count==1,"Narrative save never duplicates activity");
   boolean socialPreserved=false;var socialLogs=new LifeStore(c).read().getJSONArray("social");for(int i=0;i<socialLogs.length();i++)if(socialLogs.getJSONObject(i).optString("id").equals("night-social:"+date)&&socialLogs.getJSONObject(i).optString("feedback").equals("Enjoyed it"))socialPreserved=true;check(socialPreserved,"Omitted social details never delete old feedback");
   var nightRows=new LifeStore(c).read().getJSONArray("checkins");int nights=0;for(int i=0;i<nightRows.length();i++)if(nightRows.getJSONObject(i).optString("id").equals("night:"+date)){nights++;check(nightRows.getJSONObject(i).getString("note").equals("TEST evening walk and time with friends"),"Latest narrative preserved");}check(nights==1,"One check-in per day");
   r.waitForIdleSync();var preview=r.getUiAutomation().takeScreenshot();if(preview!=null){try(var output=new java.io.FileOutputStream(new java.io.File(c.getCacheDir(),"night-check-in-preview.png"))){preview.compress(android.graphics.Bitmap.CompressFormat.PNG,100,output);}preview.recycle();}
   r.runOnMainSync(a::finish); r.waitForIdleSync(); activity=null;
   activity=(LifeActivity)r.startActivitySync(new Intent(c,LifeActivity.class).putExtra("mode","morning").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));r.waitForIdleSync();LifeActivity morning=activity;
   r.runOnMainSync(()->{EditText note=(EditText)find(morning.getWindow().getDecorView(),"Your plans");check(note!=null,"Compact morning input available");note.setText("I want to read a little today");find(morning.getWindow().getDecorView(),"Save check-in").performClick();});
   var checkins=new LifeStore(c).read().getJSONArray("checkins");boolean saved=false;for(int i=0;i<checkins.length();i++)if(checkins.getJSONObject(i).optString("id").equals("morning:"+LocalDate.now())&&checkins.getJSONObject(i).optString("note").equals("I want to read a little today"))saved=true;check(saved,"Morning save persists before any model request");
   String valid=prefs.getString("state",null);var monitor=r.addMonitor(AssistantActivity.class.getName(),null,false);
   try{
    prefs.edit().putString("state","{invalid fixture").commit();
    r.runOnMainSync(()->find(morning.getWindow().getDecorView(),"Plan with my agent  →").performClick());r.waitForIdleSync();
    check(monitor.getHits()==0,"Storage failure prevents planning navigation");
   }finally{r.removeMonitor(monitor);prefs.edit().putString("state",valid).commit();}
   r.runOnMainSync(morning::finish);r.waitForIdleSync();activity=null;
   for(String mode:List.of("morning","weekly","calendar","social","events","profile","settings","privacy")) { activity=(LifeActivity)r.startActivitySync(new Intent(c,LifeActivity.class).putExtra("mode",mode).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); r.waitForIdleSync(); LifeActivity opened=activity; r.runOnMainSync(()->check(find(opened.getWindow().getDecorView(),"Back to Simplify")!=null,"Life screen rendered: "+mode)); r.runOnMainSync(opened::finish); r.waitForIdleSync(); activity=null; }
   return "Single narrative night check-in, legacy log preservation and morning failure boundary";
  } finally { if(activity!=null) { LifeActivity a=activity; r.runOnMainSync(a::finish); } if(before==null) prefs.edit().remove("state").commit(); else prefs.edit().putString("state",before).commit(); new LifeStore(c).document(); RoutineReceiver.restore(c); }
 }
}

