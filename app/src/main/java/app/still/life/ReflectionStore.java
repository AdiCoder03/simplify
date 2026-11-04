package app.still.life;

import java.time.*;
import java.util.*;
import org.json.*;

/** Explicit self-reflections in the existing life journal; no new schedule, score or automatic profile extraction. */
public final class ReflectionStore {
    private final LifeStore journal;
    public ReflectionStore(LifeStore journal){this.journal=journal;}
    public static String prompt(String kind) {
        return switch(kind) {
            case "night" -> "What helped you today, or what would you like to understand a little better?";
            case "weekly" -> "What felt worth making room for, and what would help next week feel gentler?";
            case "anytime" -> "What have you noticed about yourself?";
            default -> throw new IllegalArgumentException("Choose night, weekly or anytime reflection.");
        };
    }
    public String save(String requestId,LocalDate date,String kind,String question,String text,OffsetDateTime now) {
        UUID.fromString(requestId);prompt(kind);
        if(date==null||now==null||date.isAfter(now.toLocalDate())||question==null||question.length()>300||text==null||text.isBlank()||text.length()>6000)
            throw new IllegalArgumentException("Use your own reflection of 1–6,000 characters and a date that is not in the future.");
        String recordId=kind.equals("anytime")?requestId:kind+":"+date;
        return journal.change(requestId,state->{
            JSONArray before=state.getJSONArray("reflections"),after=new JSONArray();String created=now.toString();
            for(int i=0;i<before.length();i++) {
                JSONObject row=before.getJSONObject(i);
                if(row.getString("id").equals(recordId))created=row.getString("created_at");else after.put(row);
            }
            after.put(new JSONObject().put("id",recordId).put("date",date.toString()).put("kind",kind)
                .put("prompt",question).put("text",text.trim()).put("source","explicit_self_report")
                .put("created_at",created).put("updated_at",now.toString()));
            state.put("reflections",after);return "Reflection saved on your phone.";
        });
    }
    public JSONArray list(LocalDate from,LocalDate through) {
        if(from==null||through==null||from.isAfter(through))throw new IllegalArgumentException("Choose a valid reflection date range.");
        JSONArray rows=journal.read().optJSONArray("reflections"),result=new JSONArray();
        for(int i=rows.length()-1;i>=0;i--){JSONObject row=rows.optJSONObject(i);LocalDate date=LocalDate.parse(row.optString("date"));if(!date.isBefore(from)&&!date.isAfter(through))result.put(row);}
        return result;
    }
    public String remove(String requestId,String recordId) {
        if(recordId==null||recordId.isBlank()||recordId.length()>80)throw new IllegalArgumentException("Choose an existing reflection.");
        return journal.change(requestId,state->{JSONArray before=state.getJSONArray("reflections"),after=new JSONArray();boolean found=false;
            for(int i=0;i<before.length();i++){JSONObject row=before.getJSONObject(i);if(row.getString("id").equals(recordId))found=true;else after.put(row);}
            if(!found)throw new IllegalArgumentException("That reflection is no longer available.");
            state.put("reflections",after);return "Reflection removed from your current journal.";
        });
    }
}
