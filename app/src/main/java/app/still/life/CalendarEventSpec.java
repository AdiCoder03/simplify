package app.still.life;

import org.json.*;
import java.time.*;
import java.util.*;

/** Bounded recurrence vocabulary; arbitrary RRULE text and attendee messaging are not exposed. */
public final class CalendarEventSpec {
    public final String title,description,location,recurrence,timezone; public final long start,end; public final boolean allDay;
    public final int reminderMinutes;
    public CalendarEventSpec(JSONObject data) throws JSONException {
        title=data.getString("title").trim(); description=data.optString("description"); location=data.optString("location"); allDay=data.getBoolean("all_day"); recurrence=data.getString("recurrence");
        reminderMinutes=data.optInt("reminder_minutes",allDay?1440:30); if(reminderMinutes<0||reminderMinutes>40320) throw new IllegalArgumentException("Choose a calendar reminder within 28 days of the event.");
        if(title.isEmpty()||title.length()>200||description.length()>2000||location.length()>400||!Set.of("none","daily","weekly","monthly","yearly").contains(recurrence)) throw new IllegalArgumentException("Invalid calendar event details.");
        OffsetDateTime a=OffsetDateTime.parse(data.getString("start_at")),b=OffsetDateTime.parse(data.getString("end_at"));
        timezone=allDay?"UTC":ZoneId.of(data.getString("timezone")).getId();
        if(allDay) { start=a.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(); end=b.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(); }
        else { start=a.toInstant().toEpochMilli(); end=b.toInstant().toEpochMilli(); }
        if(end<=start||end-start>31L*86400000L) throw new IllegalArgumentException("Choose an end after the start, within 31 days.");
    }
    public String rrule() { return recurrence.equals("none")?"":"FREQ="+recurrence.toUpperCase(Locale.ROOT); }
}
