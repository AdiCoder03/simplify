package app.still.life;

import java.time.LocalDate;
import java.util.UUID;
import org.json.*;

/** Local canonical save succeeds independently of optional indexing or model availability. */
public final class MorningCheckIn {
    public interface Journal { void save(String requestId,LocalDate date,String text)throws Exception; }
    public interface Index { void capture(String group,String text)throws Exception; }
    public static final class Result {
        public final boolean indexed;
        private Result(boolean indexed){this.indexed=indexed;}
    }
    private final Journal journal;
    private final Index index;
    public MorningCheckIn(Journal journal,Index index){this.journal=journal;this.index=index;}

    public Result save(String requestId,LocalDate date,String text)throws Exception {
        UUID.fromString(requestId);
        if(date==null||text==null||text.length()>6000)throw new IllegalArgumentException("Keep a check-in under 6,000 characters.");
        String value=text.trim();
        journal.save(requestId,date,value); // Failure must propagate; planning must not proceed as though saved.
        if(value.length()>2000)return new Result(false); // Index currently supports bounded capture only.
        try{index.capture("morning:"+date,value);return new Result(true);}
        catch(Exception unavailable){app.simplify.diagnostics.FailureLog.capture("MorningCheckIn","catch_1",unavailable);return new Result(false);} // Canonical note is already safe.
    }

    public static void put(JSONObject state,LocalDate date,String text)throws JSONException {
        String id="morning:"+date;JSONArray entries=state.getJSONArray("checkins"),updated=new JSONArray();
        for(int i=0;i<entries.length();i++)if(!entries.getJSONObject(i).optString("id").equals(id))updated.put(entries.get(i));
        updated.put(new JSONObject().put("id",id).put("date",date.toString()).put("kind","morning").put("note",text).put("minutes","").put("social",false));
        state.put("checkins",updated);
    }
}
