package app.still.agent;

import app.still.Task;
import org.json.*;
import java.util.*;

/** Storage port. The implementation commits task changes and the execution receipt together. */
public interface AgentRepository {
    State load();
    void commit(State state,String requestId,JSONObject receipt);
    JSONObject receipt(String requestId);
    final class State {
        public final List<Task> tasks;
        public final SortedMap<String,String> defaults;
        public final String revision;
        public int nextId;
        public State(List<Task> tasks,SortedMap<String,String> defaults,int nextId,String revision) {
            this.tasks=tasks; this.defaults=defaults; this.nextId=nextId; this.revision=revision;
        }
        public Task task(int id) { for(Task t:tasks) if(t.id==id) return t; throw new IllegalArgumentException("That task no longer exists."); }
    }
}
