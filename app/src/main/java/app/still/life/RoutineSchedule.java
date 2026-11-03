package app.still.life;
import org.json.JSONObject;
import java.time.*;
/** Local calendar schedules, including waking-window mood intervals and a monthly review. */
public final class RoutineSchedule{
 public static ZonedDateTime next(String routine,JSONObject config,ZonedDateTime now){
  if(routine.equals("mood"))return mood(config,now);
  String fallback=routine.equals("morning")?"09:00":routine.equals("night")?"22:00":"15:00";LocalTime hour=LocalTime.parse(LifeStore.time(config,routine+"_time",fallback));ZonedDateTime next=now.toLocalDate().atTime(hour).atZone(now.getZone());
  if(routine.equals("monthly")){next=YearMonth.from(now).atDay(1).atTime(hour).atZone(now.getZone());if(!next.isAfter(now))next=YearMonth.from(now).plusMonths(1).atDay(1).atTime(hour).atZone(now.getZone());}
  else if(routine.equals("weekly")){int day=Math.max(1,Math.min(7,config.optInt("weekly_day",7)));while(next.getDayOfWeek().getValue()!=day||!next.isAfter(now))next=next.plusDays(1);}
  else if(!next.isAfter(now))next=next.plusDays(1);return next;
 }
 private static ZonedDateTime mood(JSONObject c,ZonedDateTime now){LocalTime start=LocalTime.parse(LifeStore.time(c,"mood_start","10:30")),end=LocalTime.parse(LifeStore.time(c,"mood_end","21:00"));if(!start.isBefore(end)){start=LocalTime.of(10,30);end=LocalTime.of(21,0);}int gap=Math.max(180,Math.min(240,c.optInt("mood_interval_minutes",210)));long pause=c.optLong("mood_paused_until",0);ZonedDateTime after=pause>now.toInstant().toEpochMilli()?Instant.ofEpochMilli(pause).atZone(now.getZone()):now;for(int day=0;day<3;day++){LocalDate date=after.toLocalDate().plusDays(day);for(LocalDateTime candidate=date.atTime(start);!candidate.toLocalTime().isAfter(end)&&candidate.toLocalDate().equals(date);candidate=candidate.plusMinutes(gap)){ZonedDateTime slot=candidate.atZone(now.getZone());if(slot.isAfter(after))return slot;}}throw new IllegalStateException("Could not calculate mood schedule.");}
}
