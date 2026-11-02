package app.still.agent;

import org.json.*;
import java.util.*;

/** Provider-independent, untrusted intent. Only ActionRegistry may interpret tools. */
public final class AgentPlan {
    public static final int VERSION=1;
    public final List<Action> actions;
    public final String answer;
    public final List<String> assumptions;
    public AgentPlan(List<Action> actions,String answer,List<String> assumptions) {
        this.actions=Collections.unmodifiableList(new ArrayList<>(actions)); this.answer=answer; this.assumptions=Collections.unmodifiableList(new ArrayList<>(assumptions));
    }
    public static final class Action {
        public final String tool; public final JSONObject args;
        public Action(String tool,JSONObject args) { this.tool=tool; this.args=args; }
    }
    public static AgentPlan parse(String text) throws JSONException {
        if(text==null||text.length()>24000) throw new IllegalArgumentException("The model returned an oversized response.");
        String json=text.trim(); if(json.startsWith("```json\n")&&json.endsWith("```")) json=json.substring(8,json.length()-3).trim();
        JSONObject root=new JSONObject(json); only(root,"version","actions","answer","assumptions");
        if(root.getInt("version")!=VERSION) throw new IllegalArgumentException("Unsupported agent protocol.");
        JSONArray array=root.getJSONArray("actions"); if(array.length()>8) throw new IllegalArgumentException("A request can contain at most eight actions.");
        List<Action> actions=new ArrayList<>();
        for(int i=0;i<array.length();i++) { JSONObject a=array.getJSONObject(i); only(a,"tool","args"); actions.add(new Action(a.getString("tool"),a.getJSONObject("args"))); }
        String answer=root.getString("answer"); if(answer.length()>3000) throw new IllegalArgumentException("Answer is too long.");
        List<String> assumptions=new ArrayList<>(); JSONArray notes=root.getJSONArray("assumptions");
        if(notes.length()>8) throw new IllegalArgumentException("Too many assumptions.");
        for(int i=0;i<notes.length();i++) { String note=notes.getString(i); if(note.length()>300) throw new IllegalArgumentException("Assumption is too long."); assumptions.add(note); }
        return new AgentPlan(actions,answer,assumptions);
    }
    static void only(JSONObject object,String... allowed) {
        Set<String> keys=new HashSet<>(Arrays.asList(allowed)); Iterator<String> iterator=object.keys();
        while(iterator.hasNext()) if(!keys.contains(iterator.next())) throw new IllegalArgumentException("Unexpected field in the model response.");
    }
}
