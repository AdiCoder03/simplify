package app.still.coach;
import android.content.Context;
import app.still.agent.*;
import app.still.life.LifeStore;
import org.json.*;
import java.time.*;
import java.util.*;
/** Standalone typed document/mood operations; no arbitrary file access or covert behavioral inference. */
public final class CoachActions {
 public static final Set<String> TOOLS=Set.of("edit_agent_document","read_agent_document","set_agent_profile","log_mood","coaching_feedback");
 public static AgentPlan.Action action(AgentPlan plan){if(plan.actions.stream().noneMatch(a->TOOLS.contains(a.tool)))return null;if(plan.actions.size()!=1)throw new IllegalArgumentException("Document and mood updates need a separate request. No reminder changes were applied.");return plan.actions.get(0);}
 public static String execute(Context c,String id,String input,AgentPlan.Action action)throws JSONException{return execute(c,id,input,action,null);}
 public static String execute(Context c,String id,String input,AgentPlan.Action action,JSONObject expectedDocuments)throws JSONException{
  JSONObject a=action.args;CoachStore store=new CoachStore(c);
  switch(action.tool){
   case "read_agent_document":return store.document(a.getString("document"));
   case "edit_agent_document":{String key=a.getString("document"),text=a.getString("content"),instruction=a.getString("instruction");if(instruction.isBlank()||!input.contains(instruction))throw new IllegalArgumentException("Document changes need your exact edit instruction.");return store.change(id,s->{if(expectedDocuments!=null&&!s.getJSONObject("documents").optString(key).equals(expectedDocuments.optString(key)))throw new IllegalStateException("Your document changed while I was thinking. Kept your newer edit; retry if you still want that change.");CoachStore.replaceDocument(s,key,text,instruction);return "Updated your "+key+" document. The previous version is available in Documents.";});}
   case "set_agent_profile":{String key=a.getString("key"),value=a.getString("value");if(!Set.of("name","greeting","face").contains(key)||value.isBlank()||value.length()>(key.equals("name")?40:300)||key.equals("face")&&!Set.of("round","orbit","star").contains(value))throw new IllegalArgumentException("Choose a short name/greeting or a round, orbit or star face.");return store.change(id,s->{s.getJSONObject("profile").put(key,value);return "Saved your agent’s "+key+".";});}
   case "log_mood":{int mood=a.getInt("mood"),energy=a.getInt("energy");String note=a.getString("note");if(mood<1||mood>5||energy<1||energy>5||note.length()>2000)throw new IllegalArgumentException("Use mood and energy from 1–5, with an optional short note.");return new LifeStore(c).change(id,s->{JSONArray logs=s.getJSONArray("moods");logs.put(new JSONObject().put("id",id).put("at",OffsetDateTime.now().toString()).put("mood",mood).put("energy",energy).put("note",note));return "Mood check-in saved. Thank you for taking a moment.";});}
   case "coaching_feedback":{String value=a.getString("preference");if(!Set.of("smaller_steps","less_pressure","steady_pace").contains(value))throw new IllegalArgumentException("Choose smaller_steps, less_pressure or steady_pace.");return store.change(id,s->{s.getJSONArray("events").put(new JSONObject().put("kind",value).put("at",Instant.now().toString()));s.getJSONObject("profile").put("feedback",value);return "Noted what helps you. Your preference takes priority now and in monthly reviews.";});}
   default:throw new IllegalArgumentException("Unsupported coaching tool.");
  }
 }
}
