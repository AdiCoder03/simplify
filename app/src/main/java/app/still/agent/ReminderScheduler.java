package app.still.agent;
import app.still.Task;

/** OS alarm delivery is independent of inference and can be substituted in tests. */
public interface ReminderScheduler {
    void cancel(int id);
    boolean schedule(Task task);
    void refresh();
}
