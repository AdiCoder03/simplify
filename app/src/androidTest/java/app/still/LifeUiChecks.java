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
 private static View find(View v,String label) { if(label.contentEquals(v.getContentDescription()==null?"":v.getContentDescription())||v instanceof TextView&&!(v instanceof EditText)&&((TextView)v).getText().toString().equals(label)&&!Set.of("Your day","Physical activity minutes today (optional)").contains(label)) return v; if(v instanceof ViewGroup) { ViewGroup group=(ViewGroup)v; for(int i=0;i<group.getChildCount();i++) { View found=find(group.getChildAt(i),label); if(found!=null) return found; } } return null; }
 public static String run(Instrumentation r) throws Exception {
  Context c=r.getTargetContext(); var prefs=c.getSharedPreferences("life_journal",0); String before=prefs.getString("state",null); LifeActivity activity=null;
  try {
   new LifeStore(c).change(UUID.randomUUID().toString(),s->{ s.getJSONObject("config").put("profile_learning",false); return "fixture"; });
   activity=(LifeActivity)r.startActivitySync(new Intent(c,LifeActivity.class).putExtra("mode","night").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); r.waitForIdleSync(); LifeActivity a=activity;
   r.runOnMainSync(()->{ View root=a.getWindow().getDecorView(); EditText note=(EditText)find(root,"Your day"),minutes=(EditText)find(root,"Physical activity minutes today (optional)"); check(note!=null&&minutes!=null,"Night check-in form"); note.setText("TEST evening walk"); minutes.setText("35"); find(root,"Save my night check-in").performClick(); minutes.setText("50"); find(root,"Save my night check-in").performClick(); });
   var logs=new LifeStore(c).read().getJSONArray("activities"); int count=0; for(int i=0;i<logs.length();i++) if(logs.getJSONObject(i).optString("id").equals("night:"+LocalDate.now())) { count++; check(logs.getJSONObject(i).getInt("minutes")==50,"Edited daily total persisted"); } check(count==1,"Resaving night check-in replaces daily total");
   r.runOnMainSync(a::finish); r.waitForIdleSync(); activity=null;
   for(String mode:List.of("morning","weekly","calendar","social","events","profile","settings","privacy")) { activity=(LifeActivity)r.startActivitySync(new Intent(c,LifeActivity.class).putExtra("mode",mode).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); r.waitForIdleSync(); LifeActivity opened=activity; r.runOnMainSync(()->check(find(opened.getWindow().getDecorView(),"Back to Simplify")!=null,"Life screen rendered: "+mode)); r.runOnMainSync(opened::finish); r.waitForIdleSync(); activity=null; }
   return "Real life screens and nightly check-in editing without duplicate daily totals";
  } finally { if(activity!=null) { LifeActivity a=activity; r.runOnMainSync(a::finish); } if(before==null) prefs.edit().remove("state").commit(); else prefs.edit().putString("state",before).commit(); new LifeStore(c).document(); RoutineReceiver.restore(c); }
 }
}

