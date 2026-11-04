package app.still;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.*;

/** Single-process durable task store. Performs no network IO or cloud backup. */
public final class TaskStore {
    private final SharedPreferences prefs;
    public TaskStore(Context c) { prefs=c.getSharedPreferences("still_tasks",Context.MODE_PRIVATE); }
    public List<Task> all() {
        try {
            JSONArray a=new JSONArray(prefs.getString("tasks","[]")); List<Task> list=new ArrayList<>();
            for(int i=0;i<a.length();i++) list.add(Task.from(a.getJSONObject(i)));
            list.sort(Comparator.comparingLong(t->t.due==0?Long.MAX_VALUE:t.due)); return list;
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("TaskStore","catch_1",e); throw new IllegalStateException("Task storage could not be read. Existing data has been preserved.",e); }
    }
    public Task get(int id) { for(Task t:all()) if(t.id==id) return t; return null; }
    public Task add(String title,long due,boolean daily) {
        int id=prefs.getInt("next_id",1);
        if(!prefs.edit().putInt("next_id",id+1).commit()) throw new IllegalStateException("Could not reserve task ID");
        Task t=new Task(id,title,due,daily); put(t); return t;
    }
    public void put(Task task) {
        List<Task> list=all(); list.removeIf(t->t.id==task.id); list.add(task); save(list);
    }
    public void delete(int id) { List<Task> list=all(); list.removeIf(t->t.id==id); save(list); }
    private void save(List<Task> list) {
        JSONArray a=new JSONArray(); for(Task t:list) a.put(t.json());
        if(!prefs.edit().putString("tasks",a.toString()).commit()) throw new IllegalStateException("Task could not be saved");
    }
}
