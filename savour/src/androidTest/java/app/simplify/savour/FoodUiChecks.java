package app.simplify.savour;
import android.app.*;
import android.content.*;
import android.view.*;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
final class FoodUiChecks{
 private static void check(boolean b,String text){if(!b)throw new AssertionError(text);}
 private static View find(View v,String text){if(text.contentEquals(v.getContentDescription()==null?"":v.getContentDescription())||v instanceof TextView&&((TextView)v).getText().toString().equals(text))return v;if(v instanceof ViewGroup){var g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View n=find(g.getChildAt(i),text);if(n!=null)return n;}}return null;}
 private static AccessibilityNodeInfo node(AccessibilityNodeInfo v,String text){if(v==null)return null;if(text.contentEquals(v.getText()==null?"":v.getText()))return v;for(int i=0;i<v.getChildCount();i++){var n=node(v.getChild(i),text);if(n!=null)return n;}return null;}
 static String run(Instrumentation r)throws Exception{Activity a=r.startActivitySync(new Intent(r.getTargetContext(),FoodActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));try{r.waitForIdleSync();final Throwable[] error={null};r.runOnMainSync(()->{try{View root=a.getWindow().getDecorView();check(find(root,"Search cravings or dishes")!=null,"Craving search stays on home");check(find(root,"Appearance")==null&&find(root,"Your taste")==null,"Secondary actions are outside main layout");View menu=find(root,"Savour menu");check(menu!=null,"Dedicated Savour menu");menu.performClick();}catch(Throwable e){error[0]=e;}});if(error[0]!=null)throw new AssertionError(error[0]);r.waitForIdleSync();boolean exposed=false;long deadline=SystemClock.uptimeMillis()+5000;while(SystemClock.uptimeMillis()<deadline){var root=r.getUiAutomation().getRootInActiveWindow();if(node(root,"Appearance")!=null&&node(root,"My taste profile")!=null&&node(root,"Restaurant & outlet")!=null){exposed=true;break;}SystemClock.sleep(80);}check(exposed,"Menu exposes appearance, profile and filters after accessibility window settles");r.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);return "Clean Savour home, accessible menu and secondary navigation";}finally{r.runOnMainSync(a::finish);}}
}
