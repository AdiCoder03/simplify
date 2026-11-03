package app.still;
import java.util.List;
/** Upcoming events are not demands for attention. Only due, unfinished reminders surface on home. */
final class HomeMoment {
 static Task due(List<Task> tasks,long now) { return tasks.stream().filter(t->t.state.equals("ringing")||t.state.equals("scheduled")&&t.due>0&&t.due<=now).min(java.util.Comparator.comparingLong(t->t.due)).orElse(null); }
}
