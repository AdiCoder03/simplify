package app.still;

import android.app.*;
import android.content.*;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import app.still.agent.*;
import org.json.*;
import java.util.*;

/** Runs only on a disposable emulator with both same-signed apps installed. */
final class CompanionChecks {
    private static void check(boolean yes,String label) { if(!yes) throw new AssertionError(label); }
    private static View find(View root,String text) { if(root instanceof TextView&&((TextView)root).getText().toString().equals(text)||text.equals(root.getContentDescription())) return root; if(root instanceof ViewGroup) { ViewGroup group=(ViewGroup)root; for(int i=0;i<group.getChildCount();i++) { View found=find(group.getChildAt(i),text); if(found!=null) return found; } } return null; }
    private static boolean contains(AccessibilityNodeInfo node,String text) { if(node==null) return false; if(text.contentEquals(node.getText()==null?"":node.getText())) return true; for(int i=0;i<node.getChildCount();i++) if(contains(node.getChild(i),text)) return true; return false; }
    private static AccessibilityNodeInfo node(AccessibilityNodeInfo root,String text) { if(root==null) return null; if(text.contentEquals(root.getText()==null?"":root.getText())) return root; for(int i=0;i<root.getChildCount();i++) { var found=node(root.getChild(i),text); if(found!=null) return found; } return null; }
    static List<String> run(Instrumentation inst) throws Exception {
        var context=inst.getTargetContext(); check(CompanionApps.available(context),"Install both signed debug APKs before companion checks");
        check(CompanionRequests.direct("Open Savour")&&CompanionRequests.direct("I'm craving crunchy and spicy")&&CompanionRequests.direct("Order dinner"),"Explicit food commands route locally");
        check(!CompanionRequests.direct("Remind me to order dinner tomorrow at 8 pm"),"Future reminders are not hijacked");
        check(CompanionRequests.request(CompanionRequests.directPlan("Open Savour")).equals("Open Savour"),"Handoff request preserved verbatim");
        boolean rejected=false; try { var actions=new ArrayList<>(CompanionRequests.directPlan("Open Savour").actions); actions.add(new AgentPlan.Action("list_tasks",new JSONObject().put("filter","open"))); CompanionRequests.request(new AgentPlan(actions,"",List.of())); } catch(IllegalArgumentException e) { rejected=true; }
        check(rejected,"No mixed reminder and companion batch");
        Intent intent=CompanionApps.request(context,UUID.randomUUID().toString(),"spicy food"); check(intent.getComponent().getPackageName().equals(CompanionApps.FOOD)&&intent.getIntExtra("version",0)==1,"Explicit fixed target and version");
        List<String> passed=new ArrayList<>(); passed.add("Master routing, reminder precedence, signed target and isolated handoff contract");

        String prompt="I'm craving crunchy and spicy"; Activity assistant=inst.startActivitySync(new Intent(context,AssistantActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        try {
            inst.runOnMainSync(()->{ EditText input=(EditText)find(assistant.getWindow().getDecorView(),"Request for Simplify"); check(input!=null,"Agent composer visible"); input.setText(prompt); View send=find(assistant.getWindow().getDecorView(),"Send request"); check(send!=null,"Send action visible"); send.performClick(); });
            long deadline=SystemClock.uptimeMillis()+10000; boolean arrived=false;
            while(SystemClock.uptimeMillis()<deadline) { var root=inst.getUiAutomation().getRootInActiveWindow(); if(contains(root,"savour.")&&contains(root,prompt)) { arrived=true; break; } SystemClock.sleep(80); }
            check(arrived,"Real cross-app handoff delivered full craving request");
            var back=node(inst.getUiAutomation().getRootInActiveWindow(),"‹  Back to Simplify"); check(back!=null&&back.performAction(AccessibilityNodeInfo.ACTION_CLICK),"Companion return action is available");
            boolean returned=false; deadline=SystemClock.uptimeMillis()+8000;
            while(SystemClock.uptimeMillis()<deadline) { JSONArray runs=new AgentJournal(context).all(); for(int i=0;i<runs.length();i++) { JSONObject run=runs.getJSONObject(i); if(run.optString("input").equals(prompt)&&run.optString("status").equals("done")&&run.optString("output").contains("Reviewed your food memories")) returned=true; } if(returned) break; SystemClock.sleep(80); }
            check(returned,"Signed result reaches the master without a purchase claim"); passed.add("Real Simplify → Savour → Simplify request and result round trip");
        } finally { inst.runOnMainSync(assistant::finish); }
        return passed;
    }
}
