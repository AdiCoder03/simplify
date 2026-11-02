package app.still;

import java.time.*;
import java.util.Locale;
import java.util.regex.*;

/** Deliberately bounded offline parser. Never invents a deadline for unrecognised text. */
public final class CommandParser {
    public static final class Result {
        private final String title,note; private final long due; private final boolean daily;
        public Result(String title,long due,boolean daily,String note) { this.title=title; this.due=due; this.daily=daily; this.note=note; }
        public String title() { return title; } public long due() { return due; } public boolean daily() { return daily; } public String note() { return note; }
    }
    public static Result parse(String input,ZonedDateTime now) {
        String s=input.trim().replaceFirst("(?i)^remind me to\\s+","");
        if(s.isBlank()) throw new IllegalArgumentException("Tell me what you need to remember.");
        Matcher m=Pattern.compile("(?i)^(.+?)\\s+in\\s+(\\d+)\\s+(minute|minutes|min|hour|hours|day|days)$").matcher(s);
        if(m.matches()) {
            long n=Long.parseLong(m.group(2)); if(n<1||n>525600) throw new IllegalArgumentException("Choose a shorter positive interval.");
            String unit=m.group(3).toLowerCase(Locale.ROOT);
            ZonedDateTime due=unit.startsWith("day")?now.plusDays(n):unit.startsWith("hour")?now.plusHours(n):now.plusMinutes(n);
            return new Result(m.group(1),due.toInstant().toEpochMilli(),false,"");
        }
        m=Pattern.compile("(?i)^(.+?)\\s+(?:(tomorrow|today|every day)\\s+)?at\\s+(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?$").matcher(s);
        if(m.matches()) {
            int hour=Integer.parseInt(m.group(3)),minute=m.group(4)==null?0:Integer.parseInt(m.group(4));
            String ap=m.group(5),day=m.group(2)==null?"":m.group(2).toLowerCase(Locale.ROOT);
            if(minute>59||hour>23||(ap!=null&&(hour<1||hour>12))) throw new IllegalArgumentException("That time is not valid.");
            if(ap!=null) hour=hour%12+(ap.equalsIgnoreCase("pm")?12:0);
            ZonedDateTime due=now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
            if(day.equals("tomorrow")) due=due.plusDays(1);
            else if(!due.isAfter(now)) {
                if(day.equals("today")) throw new IllegalArgumentException("That time today has passed. Choose a future time.");
                due=due.plusDays(1);
            }
            return new Result(m.group(1),due.toInstant().toEpochMilli(),day.equals("every day"),ap==null?"Time interpreted using the 24-hour clock.":"");
        }
        return new Result(s,0,false,"Saved to inbox without an alarm. Use Set time to schedule it.");
    }
}
