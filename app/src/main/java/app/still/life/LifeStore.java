package app.still.life;

import android.content.*;
import org.json.*;
import java.time.*;
import java.util.*;

/** Canonical local life journal and profile. Every mutation has a durable idempotency receipt. */
public final class LifeStore {
    private static final Object LOCK=new Object(); private final SharedPreferences prefs; private final Context context; private final boolean mainStore;
    public LifeStore(Context context) { this(context,"life_journal"); }
    public LifeStore(Context context,String name) { this.context=context.getApplicationContext(); prefs=context.getSharedPreferences(name,0); mainStore=name.equals("life_journal"); }
    public interface Change { String apply(JSONObject state) throws JSONException; }
    public JSONObject read() {
        synchronized(LOCK) { try {
            JSONObject root=new JSONObject(prefs.getString("state","{}")); if(root.optInt("version",1)!=1) throw new IllegalStateException("Unsupported life journal version."); root.put("version",1);
            for(String key:List.of("activities","social","checkins","events","moods","reflections","location_plans")) if(!root.has(key)) root.put(key,new JSONArray());
            for(String key:List.of("config","facts","receipts")) if(!root.has(key)) root.put(key,new JSONObject());
            return root;
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("LifeStore","catch_1",e); throw new IllegalStateException("Life journal could not be read. Existing data is preserved."); } }
    }
    public String change(String id,Change action) {
        UUID.fromString(id);
        synchronized(LOCK) { try {
            JSONObject state=read(),receipts=state.getJSONObject("receipts"); if(receipts.has(id)) return receipts.getString(id);
            String result=action.apply(state); receipts.put(id,result); String data=state.toString();
            if(data.length()>6_000_000) throw new IllegalStateException("Life journal is full. Existing records are preserved.");
            if(!prefs.edit().putString("state",data).commit()) throw new IllegalStateException("Could not save the life journal."); if(mainStore) writeDocument(state); return result;
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("LifeStore","catch_2",e); throw new IllegalStateException("Could not save the life journal."); } }
    }
    public JSONObject config() { return read().optJSONObject("config"); }
    public java.io.File document() { JSONObject state=read(); writeDocument(state); return new java.io.File(context.getFilesDir(),"about-me.md"); }
    private void writeDocument(JSONObject state) {
        android.util.AtomicFile file=new android.util.AtomicFile(new java.io.File(context.getFilesDir(),"about-me.md")); java.io.FileOutputStream out=null;
        try { out=file.startWrite(); out.write(profileMarkdown(state).getBytes(java.nio.charset.StandardCharsets.UTF_8)); file.finishWrite(out); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeStore","catch_3",e); if(out!=null) file.failWrite(out); }
    }
    public static String time(JSONObject c,String key,String fallback) { String value=c.optString(key,fallback); try { LocalTime.parse(value); return value; } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeStore","catch_4",e); return fallback; } }
    public static void validateTime(String value) { if(!value.matches("(?:[01]\\d|2[0-3]):[0-5]\\d")) throw new IllegalArgumentException("Use a time like 09:00 or 22:00."); }
    public static void profile(JSONObject state,String operation,String key,String value,String kind,String from,String until,String source,String userText) throws JSONException {
        if(!key.matches("[a-z][a-z0-9_]{0,63}")) throw new IllegalArgumentException("Invalid profile fact key.");
        JSONObject facts=state.getJSONObject("facts");
        if(operation.equals("remove")) { if(!userText.toLowerCase(Locale.ROOT).matches("(?s).*(forget|remove|delete|no longer|don.t remember).*")) throw new IllegalArgumentException("Profile removal needs an explicit instruction to forget or remove it."); facts.remove(key); return; }
        if(!operation.equals("upsert")||!Set.of("fact","current_city","planned_city","interest","preference").contains(kind)||value.isBlank()||value.length()>800||source.isBlank()||source.length()>500||!userText.contains(source)) throw new IllegalArgumentException("A profile fact must be supported by an exact quote from your account.");
        if(!from.isEmpty()) LocalDate.parse(from); if(!until.isEmpty()) LocalDate.parse(until); if(!from.isEmpty()&&!until.isEmpty()&&LocalDate.parse(until).isBefore(LocalDate.parse(from))) throw new IllegalArgumentException("Profile dates are reversed.");
        if(kind.equals("planned_city")&&(from.isEmpty()||until.isEmpty())) throw new IllegalArgumentException("A planned city needs start and end dates.");
        facts.put(key,new JSONObject().put("value",value).put("kind",kind).put("valid_from",from).put("valid_until",until).put("source",source).put("updated_at",Instant.now().toString()));
    }
    public static String profileMarkdown(JSONObject state) {
        StringBuilder text=new StringBuilder("# About me\n\nFacts and preferences explicitly recorded from my account.\n\n"); JSONObject facts=state.optJSONObject("facts"); List<String> keys=new ArrayList<>(); facts.keys().forEachRemaining(keys::add); Collections.sort(keys);
        for(String key:keys) { JSONObject fact=facts.optJSONObject(key); if(fact==null) continue; text.append("## ").append(key.replace('_',' ')).append("\n\n").append(fact.optString("value")).append("\n\n"); if(!fact.optString("valid_from").isEmpty()||!fact.optString("valid_until").isEmpty()) text.append("Valid: ").append(fact.optString("valid_from")).append(" → ").append(fact.optString("valid_until")).append("\n\n"); text.append("Source: ").append(fact.optString("source")).append("\n\n"); }
        if(keys.isEmpty()) text.append("No personal facts recorded yet.\n");JSONArray plans=state.optJSONArray("location_plans");if(plans!=null&&plans.length()>0){text.append("\n## Expected location plans\n\n");for(int i=0;i<plans.length();i++){JSONObject plan=plans.optJSONObject(i);if(plan!=null)text.append("- ").append(plan.optString("id")).append(" · ").append(plan.optString("place")).append(" · ").append(plan.optString("start_at")).append(" → ").append(plan.optString("end_at","timestamp only")).append("\n  Source: ").append(plan.optString("source")).append("\n");}}return text.toString();
    }
    public static String city(JSONObject state,LocalDate on) {
        String current="",planned="",currentAt="",plannedAt=""; JSONObject facts=state.optJSONObject("facts"); Iterator<String> keys=facts.keys();
        while(keys.hasNext()) { JSONObject fact=facts.optJSONObject(keys.next()); if(fact==null) continue; String from=fact.optString("valid_from"),until=fact.optString("valid_until"); try { if(!from.isEmpty()&&on.isBefore(LocalDate.parse(from))||!until.isEmpty()&&on.isAfter(LocalDate.parse(until))) continue; } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeStore","catch_5",e); continue; }
            String updated=fact.optString("updated_at"); if(fact.optString("kind").equals("planned_city")&&updated.compareTo(plannedAt)>=0) { planned=fact.optString("value"); plannedAt=updated; } else if(fact.optString("kind").equals("current_city")&&updated.compareTo(currentAt)>=0) { current=fact.optString("value"); currentAt=updated; }
        } return planned.isEmpty()?current:planned;
    }
}
