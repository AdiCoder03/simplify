package app.still.life;
import app.still.agent.*;
import org.json.*;
import java.util.*;
/** Explicit navigation works without a model connection. */
public final class LifeRequests {
 public static AgentPlan direct(String input) throws JSONException {
  String value=input.toLowerCase(Locale.ROOT).strip().replaceAll("[.!?]+$",""); String mode=null;
  if(Set.of("morning check-in","morning check in","open morning check-in").contains(value)) mode="morning";
  else if(Set.of("night check-in","night check in","open night check-in").contains(value)) mode="night";
  else if(Set.of("weekly review","open weekly review").contains(value)) mode="weekly";
  else if(Set.of("open my calendar","open calendar").contains(value)) mode="calendar";
  else if(Set.of("about me","open my profile","open about me").contains(value)) mode="profile";
  else if(Set.of("find social events","show social events").contains(value)) return new AgentPlan(List.of(new AgentPlan.Action("find_social_events",new JSONObject().put("query",input))),"",List.of());
  if(Set.of("my documents","open my documents","agent documents","agent profile").contains(value)) mode="documents";
  if(Set.of("mood check-in","mood check in","log my mood").contains(value))mode="mood";
  if(Set.of("my updates","open updates","review my updates").contains(value))mode="updates";
  if(Set.of("open fitness","open stride","my workouts","fitness tracker").contains(value))mode="fitness";
  if(Set.of("open learning","open grove","my learning","learning tracker").contains(value))mode="learning";
  if(Set.of("compare food deals","food deals").contains(value))mode="deals";
  if(mode==null) return null;
  return new AgentPlan(List.of(new AgentPlan.Action("open_life_review",new JSONObject().put("mode",mode))),"",List.of());
 }
}
