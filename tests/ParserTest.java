import app.still.CommandParser;
import java.time.*;
public class ParserTest {
    static final ZonedDateTime NOW=ZonedDateTime.of(2026,11,2,15,30,0,0,ZoneId.of("Asia/Kolkata"));
    static void check(boolean ok,String name) { if(!ok) throw new AssertionError(name); }
    public static void main(String[] args) {
        var r=CommandParser.parse("Remind me to drink water in 20 minutes",NOW);
        check(r.title().equals("drink water")&&r.due()==NOW.plusMinutes(20).toInstant().toEpochMilli(),"relative");
        r=CommandParser.parse("Call mum tomorrow at 9 am",NOW);
        check(Instant.ofEpochMilli(r.due()).atZone(NOW.getZone()).getDayOfMonth()==3,"tomorrow");
        r=CommandParser.parse("Stretch every day at 8 pm",NOW); check(r.daily(),"daily");
        r=CommandParser.parse("Lunch at 12 pm",NOW); check(Instant.ofEpochMilli(r.due()).atZone(NOW.getZone()).getHour()==12,"noon");
        r=CommandParser.parse("Sleep at 12 am",NOW); check(Instant.ofEpochMilli(r.due()).atZone(NOW.getZone()).getHour()==0,"midnight");
        check(CommandParser.parse("Book something sometime",NOW).due()==0,"no fabricated deadline");
        boolean rejected=false; try { CommandParser.parse("Call today at 9 am",NOW); } catch(IllegalArgumentException e) { rejected=true; }
        check(rejected,"past today");
        rejected=false; try { CommandParser.parse("Call at 25:00",NOW); } catch(IllegalArgumentException e) { rejected=true; }
        check(rejected,"invalid hour");
        r=CommandParser.parse("Call at 9 am",NOW); check(Instant.ofEpochMilli(r.due()).atZone(NOW.getZone()).getDayOfMonth()==3,"next occurrence");
        ZonedDateTime dst=ZonedDateTime.of(2026,3,7,12,0,0,0,ZoneId.of("America/New_York"));
        r=CommandParser.parse("Walk in 1 day",dst); check(r.due()==dst.plusDays(1).toInstant().toEpochMilli(),"calendar day across DST");
        System.out.println("10 parser checks passed");
    }
}
