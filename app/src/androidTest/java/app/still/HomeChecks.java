package app.still;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;
final class HomeChecks {
 private static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 private static View find(View v,String label){if(label.contentEquals(v.getContentDescription()==null?"":v.getContentDescription())||v instanceof TextView&&((TextView)v).getText().toString().equals(label))return v;if(v instanceof ViewGroup){var group=(ViewGroup)v;for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),label);if(found!=null)return found;}}return null;}
 static List<String> run(Instrumentation r)throws Exception{
  List<String> passed=new ArrayList<>();long now=System.currentTimeMillis();Task future=new Task(1,"Future",now+60000,false),due=new Task(2,"Due",now-1000,false),done=new Task(3,"Done",now-2000,false);done.state="done";
  check(HomeMoment.due(List.of(future,done),now)==null,"Future reminders don't demand attention");check(HomeMoment.due(List.of(future,due,done),now)==due,"Only due unfinished task surfaces");passed.add("Calm home ignores future/completed tasks and surfaces only due reminders");
  var c=r.getTargetContext();var settings=c.getSharedPreferences("settings",0);boolean had=settings.contains("manual_capture"),old=CapturePreferences.manual(c);Activity activity=null;String phrase="TEST · compact home capture";
  try{
   CapturePreferences.manual(c,true);activity=r.startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));r.waitForIdleSync();Activity home=activity;
   final Throwable[] failure={null};r.runOnMainSync(()->{try{var root=home.getWindow().getDecorView();check(find(root,"Upcoming tasks")==null,"Task list is not the home view");EditText input=(EditText)find(root,"Request for Simplify");View mic=find(root,"Dictate text"),send=find(root,"Open voice mode");check(input!=null&&mic!=null&&send!=null,"Inline home composer available");check(send.isEnabled(),"Empty composer opens voice mode");input.requestFocus();input.setText(phrase);check(find(root,"Typing companion").getVisibility()==View.VISIBLE&&find(root,"Your agent’s friendly face")!=null,"Welcoming face visible while typing");send=find(root,"Send request");check(mic.getVisibility()==View.VISIBLE&&send.isEnabled(),"Mic stays visible while typing");input.clearFocus();check(mic.getVisibility()==View.VISIBLE,"Mic remains available after typing ends");check(((View)mic.getParent()).getLeft()<=input.getLeft(),"Mic sits at the left of the composer");check(send.getLayoutParams().width==Ui.dp(home,48),"Small send retains accessible touch size");send.performClick();}catch(Throwable e){failure[0]=e;}});if(failure[0]!=null)throw new AssertionError(failure[0]);
   check(new TaskStore(c).all().stream().filter(t->t.title.equals(phrase)).count()==1,"Inline manual capture saved once");passed.add("Compact home composer, typing controls and direct manual capture");
  }finally{if(activity!=null){Activity a=activity;r.runOnMainSync(a::finish);}for(Task task:new TaskStore(c).all())if(task.title.equals(phrase)){AlarmEngine.cancel(c,task.id);new TaskStore(c).delete(task.id);}if(had)CapturePreferences.manual(c,old);else settings.edit().remove("manual_capture").commit();}
  return passed;
 }
}
