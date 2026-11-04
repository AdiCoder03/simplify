package app.still.life;

import org.json.*;
import java.time.*;

/** Manual activity is authoritative; optional health totals are supporting evidence, never added twice. */
public final class LifeAudit {
    public final int manualMinutes,activeDays,goalMinutes; public final long daysSinceSocial; public final boolean socialDue;
    public LifeAudit(JSONObject state,ZonedDateTime now) {
        LocalDate today=now.toLocalDate(),start=today.minusDays(6); int total=0,days=0; java.util.Set<LocalDate> active=new java.util.HashSet<>();
        java.util.Map<LocalDate,Integer> sums=new java.util.HashMap<>(),totals=new java.util.HashMap<>(); JSONArray logs=state.optJSONArray("activities"); for(int i=0;i<logs.length();i++) { JSONObject log=logs.optJSONObject(i); try { LocalDate date=LocalDate.parse(log.optString("date")); if(!date.isBefore(start)&&!date.isAfter(today)) { int minutes=log.optInt("minutes"); if(log.optString("source").equals("night_total")) totals.put(date,minutes); else sums.merge(date,minutes,Integer::sum); } } catch(Exception ignored) {app.simplify.diagnostics.FailureLog.capture("LifeAudit","catch_1",ignored);} }
        sums.putAll(totals); for(var entry:sums.entrySet()) { int n=Math.max(0,Math.min(1440,entry.getValue())); total+=n; if(n>0) active.add(entry.getKey()); }
        manualMinutes=total; activeDays=active.size(); goalMinutes=state.optJSONObject("config").optInt("weekly_minutes",0);
        LocalDate latest=null; JSONArray social=state.optJSONArray("social"); for(int i=0;i<social.length();i++) { JSONObject log=social.optJSONObject(i); try { LocalDate date=LocalDate.parse(log.optString("date")); if(!date.isAfter(today)&&(latest==null||date.isAfter(latest))) latest=date; } catch(Exception ignored) {app.simplify.diagnostics.FailureLog.capture("LifeAudit","catch_2",ignored);} }
        JSONObject config=state.optJSONObject("config"); if(latest==null&&!config.optString("social_goal_started").isBlank()) try { latest=LocalDate.parse(config.optString("social_goal_started")); } catch(Exception ignored) {app.simplify.diagnostics.FailureLog.capture("LifeAudit","catch_3",ignored);}
        daysSinceSocial=latest==null?-1:java.time.temporal.ChronoUnit.DAYS.between(latest,today); socialDue=config.optBoolean("social_goal",false)&&daysSinceSocial>=config.optInt("social_gap_days",14);
    }
    public String summary() { return "Last 7 days: "+manualMinutes+" manually logged activity minutes across "+activeDays+" days.\n"+(goalMinutes==0?"Set your own weekly target to assess progress.":manualMinutes>=goalMinutes?"Your logged activity meets your "+goalMinutes+"-minute target.":"Your log is "+(goalMinutes-manualMinutes)+" minutes below your "+goalMinutes+"-minute target. Missing logs do not prove inactivity.")+"\n"+(daysSinceSocial<0?"No social baseline recorded yet.":"Last confirmed social activity / goal start: "+daysSinceSocial+" days ago."); }
}
