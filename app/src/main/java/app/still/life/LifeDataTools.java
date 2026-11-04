package app.still.life;
import org.json.*;
import java.time.*;
import java.util.*;
import app.simplify.diagnostics.FailureLog;

/** Headless access to the same canonical profile/check-in/audit data, with no model or UI side effects. */
public final class LifeDataTools {
    public static final Set<String> TOOLS=Set.of("read_profile","read_checkins","read_life_audit","save_checkin");
    public static JSONObject execute(LifeStore store,String request,String source,String tool,JSONObject args,ZonedDateTime now)throws JSONException {
        Set<String> fields=switch(tool){case "read_profile"->Set.of("cursor","limit");case "read_checkins"->Set.of("days","cursor","limit");case "read_life_audit"->Set.of("scope");case "save_checkin"->Set.of("date","kind","text");default->throw new IllegalArgumentException("Unknown headless life tool");};
        Iterator<String> supplied=args.keys();while(supplied.hasNext())if(!fields.contains(supplied.next()))throw new IllegalArgumentException("Unexpected life-tool argument");
        for(String field:fields){Object value=args.get(field);if(Set.of("days","limit").contains(field)){if(!(value instanceof Number)||!Double.isFinite(((Number)value).doubleValue())||((Number)value).doubleValue()!=Math.rint(((Number)value).doubleValue()))throw new IllegalArgumentException("Use an integer read bound");}else if(!(value instanceof String))throw new IllegalArgumentException("Use text for this argument");}
        if(tool.equals("read_profile")){
            int limit=limit(args,40);String cursor=args.getString("cursor");if(cursor.length()>64)throw new IllegalArgumentException("Invalid profile cursor");JSONObject facts=store.read().getJSONObject("facts"),page=new JSONObject();List<String> keys=new ArrayList<>();facts.keys().forEachRemaining(keys::add);Collections.sort(keys);int count=0;String last="";boolean more=false;
            for(String key:keys){if(!cursor.isEmpty()&&key.compareTo(cursor)<=0)continue;JSONObject next=new JSONObject(page.toString()).put(key,facts.get(key));if(count==limit||count>0&&next.toString().length()>50000){more=true;break;}page=next;last=key;count++;}
            return new JSONObject().put("facts",page).put("next_cursor",more?last:"").put("total_facts",facts.length());
        }
        if(tool.equals("read_checkins")){
            int days=args.getInt("days"),limit=limit(args,8);if(days<1||days>366)throw new IllegalArgumentException("Choose 1–366 days");String cursor=args.getString("cursor");LocalDate start=now.toLocalDate().minusDays(days-1),end=now.toLocalDate();List<JSONObject> notes=new ArrayList<>();JSONArray entries=store.read().getJSONArray("checkins");
            for(int i=0;i<entries.length();i++){JSONObject row=entries.getJSONObject(i);try{LocalDate date=LocalDate.parse(row.getString("date"));if(!date.isBefore(start)&&!date.isAfter(end))notes.add(new JSONObject().put("id",row.getString("id")).put("date",date.toString()).put("kind",row.getString("kind")).put("note",row.optString("note")));}catch(Exception failure){FailureLog.capture("life_tools","read_checkin",failure);}}
            notes.sort(Comparator.comparing((JSONObject row)->row.optString("date")).reversed().thenComparing(row->row.optString("id")));int offset=0;if(!cursor.isEmpty()){offset=-1;for(int i=0;i<notes.size();i++)if(notes.get(i).optString("id").equals(cursor))offset=i+1;if(offset<0)throw new IllegalArgumentException("Check-in cursor expired; restart the read");}
            JSONArray page=new JSONArray();for(int i=offset;i<Math.min(notes.size(),offset+limit);i++){if(page.length()>0&&page.toString().length()+notes.get(i).toString().length()>50000)break;page.put(notes.get(i));}boolean more=offset+page.length()<notes.size();return new JSONObject().put("checkins",page).put("next_cursor",more?page.getJSONObject(page.length()-1).getString("id"):"").put("missing_topics_are_unknown",true);
        }
        if(tool.equals("read_life_audit")){
            if(!args.getString("scope").equals("week"))throw new IllegalArgumentException("Only the current weekly audit is supported");
            JSONObject state=store.read();LifeAudit audit=new LifeAudit(state,now);LocalDate start=now.toLocalDate().minusDays(6);boolean known=false;JSONArray logs=state.getJSONArray("activities");
            for(int i=0;i<logs.length();i++)try{JSONObject entry=logs.getJSONObject(i);LocalDate date=LocalDate.parse(entry.getString("date"));if(!date.isBefore(start)&&!date.isAfter(now.toLocalDate())&&entry.opt("minutes") instanceof Number)known=true;}catch(Exception failure){FailureLog.capture("life_tools","audit_record",failure);}
            return new JSONObject().put("period_start",start.toString()).put("period_end",now.toLocalDate().toString()).put("manual_activity_minutes",known?audit.manualMinutes:JSONObject.NULL).put("logged_active_days",known?audit.activeDays:JSONObject.NULL)
                .put("weekly_target_minutes",audit.goalMinutes>0?audit.goalMinutes:JSONObject.NULL).put("social_days_since_confirmed_activity_or_goal_start",audit.daysSinceSocial>=0?audit.daysSinceSocial:JSONObject.NULL).put("social_review_due",audit.socialDue)
                .put("missing_records_are_not_inactivity",true).put("health_connect_included",false).put("summary",audit.summary());
        }
        if(tool.equals("save_checkin")){
            String text=args.getString("text"),kind=args.getString("kind");LocalDate date=LocalDate.parse(args.getString("date"));
            if(!Set.of("morning","night").contains(kind)||text.isBlank()||text.length()>6000||source==null||!source.contains(text)||date.isAfter(now.toLocalDate())||date.isBefore(now.toLocalDate().minusYears(5)))throw new IllegalArgumentException("A check-in needs your exact words and a valid morning/night date");
            String result=store.change(request,state->{if(kind.equals("night"))NightCheckIn.put(state,date,text);else MorningCheckIn.put(state,date,text);return "Check-in saved on your phone.";});
            return new JSONObject().put("result",result).put("checkin_id",kind+":"+date).put("automatic_model_call",false).put("unmentioned_structured_records_preserved",true);
        }
        throw new IllegalArgumentException("Unknown headless life tool");
    }
    private static int limit(JSONObject args,int maximum)throws JSONException{int value=args.getInt("limit");if(value<1||value>maximum)throw new IllegalArgumentException("Read limit out of range");return value;}
}
