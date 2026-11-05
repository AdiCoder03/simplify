package app.still.integrations;
import android.content.Context;
import android.os.*;
import app.still.agent.*;
import app.still.coach.*;
import app.still.life.*;
import app.still.domains.DomainActions;
import app.still.CompanionData;
import app.simplify.diagnostics.FailureLog;
import org.json.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.security.MessageDigest;

/** Direct execution uses existing domain handlers and task validation, never a model or foreground chat. */
public final class ExternalToolGateway implements McpSession.Access {
    private final Context context;private final int uid;private final AgentGrantStore grants;
    public ExternalToolGateway(Context context,int uid){this.context=context.getApplicationContext();this.uid=uid;grants=new AgentGrantStore(context);}
    public boolean allows(String scope){return grants.principal(uid,scope)!=null;}
    public boolean ready(String tool){
        if(CapabilityCatalog.INTERACTIVE.contains(tool))return false;
        if(tool.equals("web_search"))return allows("models:invoke")&&app.still.auth.ChatGptAccount.get(context).connected();
        if(Set.of("search_food_memories","save_food_memory").contains(tool))return CompanionData.available(context,CompanionData.FOOD);
        if(Set.of("log_workout","log_cardio","log_meal","log_body_measurement","read_fitness").contains(tool))return app.still.domains.DomainStore.available(context,CompanionData.FITNESS);
        if(Set.of("add_skill","save_learning_source","log_learning","set_source_progress","read_learning").contains(tool))return app.still.domains.DomainStore.available(context,"app.simplify.grove");
        if(Set.of("create_calendar_event","list_calendar_events").contains(tool))return new DeviceCalendar(context).allowed();return true;
    }
    public static String revision(String text)throws Exception{byte[] bytes=MessageDigest.getInstance("SHA-256").digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));StringBuilder hash=new StringBuilder();for(byte b:bytes)hash.append(String.format(Locale.ROOT,"%02x",b&255));return hash.toString();}
    public JSONObject execute(String tool,JSONObject input)throws Exception{
        String principal=grants.principal(uid,CapabilityCatalog.scope(tool));if(principal==null||!ready(tool))throw new SecurityException("Agent access is not approved");
        if(tool.equals("get_diagnostics")){
            JSONObject snapshot=FailureLog.read(context);JSONArray events=snapshot.getJSONArray("events"),page=new JSONArray();int end=events.length(),limit=input.optInt("limit",30);String cursor=input.optString("cursor");
            if(limit<1||limit>30)throw new IllegalArgumentException("Diagnostic page limit is 1–30");
            if(!cursor.isEmpty()){end=-1;for(int i=0;i<events.length();i++)if(events.getJSONObject(i).getString("id").equals(cursor))end=i;if(end<0)throw new IllegalArgumentException("Diagnostic cursor expired; restart from the newest page");}
            int start=Math.max(0,end-limit);for(int i=start;i<end;i++)page.put(events.get(i));snapshot.put("events",page).put("total_events",events.length()).put("next_cursor",start>0?events.getJSONObject(start).getString("id"):"");return snapshot;
        }
        String external=input.getString("request_id");if(!UUID.fromString(external).toString().equals(external.toLowerCase(Locale.ROOT)))throw new IllegalArgumentException("Use a canonical request UUID");String userText=input.getString("user_text");if(userText.length()>2000)throw new IllegalArgumentException("Keep source text under 2,000 characters");
        String request=UUID.nameUUIDFromBytes((principal+":"+external).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();JSONObject args=new JSONObject(input.toString());args.remove("request_id");args.remove("user_text");
        if(tool.equals("web_search")){if(!allows("models:invoke"))throw new SecurityException("Online model access required");if(args.getBoolean("needs_location")&&args.getString("location").isBlank()&&!allows("location:read"))throw new SecurityException("Location access requires a separate grant");return new JSONObject().put("result",app.still.search.WebSearch.execute(context,userText,args,java.time.ZonedDateTime.now()));}
        AgentPlan.Action action=new AgentPlan.Action(tool,args);AgentPlan plan=new AgentPlan(List.of(action),"",List.of());
        if(tool.equals("set_life_preference")&&args.optString("key").equals("profile_learning")&&args.optString("value").equals("true")&&!allows("models:invoke"))throw new SecurityException("Enabling online profile learning requires separate models:invoke approval");
        if(tool.equals("read_agent_document")){String text=new CoachStore(context).document(args.getString("document"));return new JSONObject().put("text",text).put("document_revision",revision(text));}
        String result;
        if(CoachActions.TOOLS.contains(tool)){
            JSONObject expected=null;if(tool.equals("edit_agent_document")){String expectedRevision=args.getString("document_revision");args.remove("document_revision");CoachStore store=new CoachStore(context);JSONObject prior=store.read().getJSONObject("receipts");if(prior.has(request))return new JSONObject().put("result",prior.getString(request)).put("request_id",external);if(!revision(store.document(args.getString("document"))).equals(expectedRevision))throw new IllegalStateException("Document changed; read the current version before editing");expected=store.context().getJSONObject("documents");}
            result=CoachActions.execute(context,request,userText,action,expected);
        }else if(LifeActions.TOOLS.contains(tool))result=LifeActions.execute(context,request,userText,action,ZonedDateTime.now());
        else if(DomainActions.TOOLS.contains(tool))result=DomainActions.execute(context,request,userText,action);
        else{
            // TaskStore/UI mutations use the same main-thread serialization as the built-in agent.
            FutureTask<JSONObject> task=new FutureTask<>(()->{if(!allows(CapabilityCatalog.scope(tool)))throw new SecurityException("Agent grant was revoked");AndroidAgentRepository repository=new AndroidAgentRepository(context);return new ActionExecutor(repository,AndroidAgentRepository.scheduler(context),ActionRegistry.standard()).execute(request,repository.load().revision,plan,ZonedDateTime.now());});
            if(Looper.myLooper()==Looper.getMainLooper())task.run();else new Handler(Looper.getMainLooper()).post(task);
            // Once queued, wait for the actual receipt. A timeout must not claim a queued mutation was cancelled.
            return new JSONObject().put("receipt",task.get()).put("request_id",external);
        }
        if((LifeDataTools.TOOLS.contains(tool)||tool.equals("read_location_plans")))return new JSONObject().put("data",new JSONObject(result)).put("request_id",external);
        return new JSONObject().put("result",result).put("request_id",external);
    }
}
