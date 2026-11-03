package app.still.life;

import org.json.JSONObject;
import java.time.*;

/** Calendar-aware next occurrence calculation, independently testable across DST and timezone changes. */
public final class RoutineSchedule {
    public static ZonedDateTime next(String routine,JSONObject config,ZonedDateTime now) {
        String time=LifeStore.time(config,routine+"_time",routine.equals("morning")?"09:00":routine.equals("night")?"22:00":"15:00"); LocalTime hour=LocalTime.parse(time);
        ZonedDateTime next=now.toLocalDate().atTime(hour).atZone(now.getZone());
        if(routine.equals("weekly")) { int day=Math.max(1,Math.min(7,config.optInt("weekly_day",7))); while(next.getDayOfWeek().getValue()!=day||!next.isAfter(now)) next=next.plusDays(1); }
        else if(!next.isAfter(now)) next=next.plusDays(1);
        return next;
    }
}
