package app.still;

import org.json.JSONObject;

public final class Task {
    public int id;
    public String title, state;
    public long due;
    public boolean daily;
    public int dailyHour, dailyMinute;
    public Task(int id, String title, long due, boolean daily) {
        this.id=id; this.title=title; this.due=due; this.daily=daily; state=due>0?"scheduled":"inbox";
        if(due>0) { var time=java.time.Instant.ofEpochMilli(due).atZone(java.time.ZoneId.systemDefault()); dailyHour=time.getHour(); dailyMinute=time.getMinute(); }
    }
    public JSONObject json() {
        JSONObject o=new JSONObject();
        try { o.put("id",id); o.put("title",title); o.put("due",due); o.put("daily",daily); o.put("state",state); o.put("hour",dailyHour); o.put("minute",dailyMinute); }
        catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("Task","catch_1",e); throw new IllegalStateException(e); }
        return o;
    }
    public static Task from(JSONObject o) {
        Task t=new Task(o.optInt("id"),o.optString("title"),o.optLong("due"),o.optBoolean("daily"));
        t.state=o.optString("state","inbox"); t.dailyHour=o.optInt("hour",t.dailyHour); t.dailyMinute=o.optInt("minute",t.dailyMinute); return t;
    }
}
