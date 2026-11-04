package app.still.life;

import java.time.LocalDate;
import java.util.UUID;
import org.json.*;

/** One account of the day. Omitted details never erase previously recorded movement/social data. */
public final class NightCheckIn {
    private final LifeStore store;
    public NightCheckIn(LifeStore store){this.store=store;}
    public String save(String request,LocalDate date,String text){
        UUID.fromString(request);
        if(date==null||text==null||text.length()>6000)throw new IllegalArgumentException("Keep a check-in under 6,000 characters.");
        return store.change(request,state->{put(state,date,text.trim());return "Your day is saved on your phone.";});
    }
    public static void put(JSONObject state,LocalDate date,String text)throws JSONException {
        String id="night:"+date;JSONArray previous=state.getJSONArray("checkins"),after=new JSONArray();JSONObject entry=null;
        for(int i=0;i<previous.length();i++){
            JSONObject row=previous.getJSONObject(i);
            if(row.optString("id").equals(id))entry=new JSONObject(row.toString());else after.put(row);
        }
        if(entry==null)entry=new JSONObject();
        // A narrative edit only changes the narrative. Structured corrections belong to explicit agent actions.
        entry.put("id",id).put("date",date.toString()).put("kind","night").put("note",text);
        after.put(entry);state.put("checkins",after);
    }
}
