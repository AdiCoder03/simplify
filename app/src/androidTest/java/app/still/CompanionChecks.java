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
        check(CompanionRequests.direct("Open Savour")&&!CompanionRequests.direct("I'm craving crunchy and spicy")&&!CompanionRequests.direct("Order dinner")&&!CompanionRequests.direct("get me some pizza options")&&CompanionRequests.memoryQuery("Search my food memories for crunchy"),"Explicit food commands route locally");
        check(!CompanionRequests.direct("Remind me to order dinner tomorrow at 8 pm"),"Future reminders are not hijacked");
        check(CompanionRequests.request(CompanionRequests.directPlan("Open Savour")).equals("Open Savour"),"Handoff request preserved verbatim");
        boolean rejected=false; try { var actions=new ArrayList<>(CompanionRequests.directPlan("Open Savour").actions); actions.add(new AgentPlan.Action("list_tasks",new JSONObject().put("filter","open"))); CompanionRequests.request(new AgentPlan(actions,"",List.of())); } catch(IllegalArgumentException e) { rejected=true; }
        check(rejected,"No mixed reminder and companion batch");
        Intent intent=CompanionApps.request(context,UUID.randomUUID().toString(),"spicy food"); check(intent.getComponent().getPackageName().equals(CompanionApps.FOOD)&&intent.getIntExtra("version",0)==1,"Explicit fixed target and version");
        List<String> passed=new ArrayList<>(); passed.add("Master routing, reminder precedence, signed target and isolated handoff contract");

        // Current front-door behavior searches food data without requiring a companion UI switch.
        String fixture=UUID.randomUUID().toString(),prompt="Search my food memories for crunchy and spicy; test "+fixture;
        JSONObject dish=new JSONObject().put("id",fixture).put("name","TEST crispy paneer").put("restaurant","TEST kitchen").put("outlet","TEST outlet").put("rating",1).put("satisfied",new JSONArray().put("crunchy").put("spicy"));
        CompanionData.call(context,CompanionData.FOOD,UUID.randomUUID().toString(),"put",new JSONObject().put("kind","dishes").put("record",dish));
        Activity assistant=inst.startActivitySync(new Intent(context,AssistantActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        try {
            inst.runOnMainSync(()->{ EditText input=(EditText)find(assistant.getWindow().getDecorView(),"Request for Simplify"); check(input!=null,"Agent composer visible"); input.setText(prompt); View send=find(assistant.getWindow().getDecorView(),"Send request"); check(send!=null,"Send action visible"); send.performClick(); });
            long deadline=SystemClock.uptimeMillis()+10000; boolean completed=false; String[] answer={null};
            while(SystemClock.uptimeMillis()<deadline) {
                JSONArray runs=new AgentJournal(context).all();
                for(int i=0;i<runs.length();i++){JSONObject run=runs.getJSONObject(i);if(run.optString("input").equals(prompt)&&run.optString("status").equals("done")&&run.optString("output").contains("TEST crispy paneer")){completed=true;answer[0]=run.optString("output");}}
                if(completed)break;SystemClock.sleep(80);
            }
            check(completed,"Signed data search returns saved craving match");
            inst.waitForIdleSync();
            inst.runOnMainSync(()->check(!assistant.isFinishing()&&find(assistant.getWindow().getDecorView(),answer[0])!=null,"Food answer renders inside Simplify"));
            passed.add("Signed food-data retrieval and craving answer remain in Simplify");
        } finally {
            inst.runOnMainSync(assistant::finish);
            CompanionData.call(context,CompanionData.FOOD,UUID.randomUUID().toString(),"delete",new JSONObject().put("record_id",fixture));
        }
        return passed;
    }
}
