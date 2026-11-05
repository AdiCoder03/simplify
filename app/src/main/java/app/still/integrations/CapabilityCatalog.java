package app.still.integrations;
import app.still.agent.ToolCatalog;
import org.json.*;
import java.util.*;
/** Provider-neutral metadata. Public discovery never includes records, credentials or enabled-package state. */
public final class CapabilityCatalog {
    public static final Set<String> INTERACTIVE=Set.of("open_food_app","open_life_review","find_social_events");
    public static String scope(String name){
        if(Set.of("create_task","reschedule_task","complete_task","delete_task","restore_task","snooze_task","set_preference").contains(name))return "reminders:write";
        if(Set.of("save_location_plan","delete_location_plan").contains(name))return "profile:write";if(name.equals("read_location_plans"))return "profile:read";
        if(name.equals("web_search"))return "web:search";
        if(name.equals("list_tasks"))return "reminders:read";
        if(name.equals("create_calendar_event"))return "calendar:write";if(name.equals("list_calendar_events"))return "calendar:read";
        if(name.equals("log_activity"))return "activity:write";if(name.equals("log_social"))return "social:write";
        if(name.equals("set_life_preference"))return "routines:write";if(name.equals("update_profile"))return "profile:write";
        if(name.equals("read_profile"))return "profile:read";if(name.equals("read_checkins"))return "checkins:read";if(name.equals("save_checkin"))return "checkins:write";if(name.equals("read_life_audit"))return "reviews:read";
        if(name.equals("read_agent_document"))return "documents:read";if(name.equals("edit_agent_document"))return "documents:write";
        if(Set.of("set_agent_profile","coaching_feedback").contains(name))return "coach:write";
        if(name.equals("log_mood"))return "mood:write";
        if(Set.of("save_reflection","delete_reflection").contains(name))return "reflections:write";if(name.equals("read_reflections"))return "reflections:read";
        if(name.equals("capture_update"))return "updates:write";if(name.equals("list_updates"))return "updates:read";
        if(name.equals("save_food_memory"))return "food:write";if(name.equals("search_food_memories"))return "food:read";
        if(Set.of("log_workout","log_cardio","log_meal","log_body_measurement").contains(name))return "fitness:write";if(name.equals("read_fitness"))return "fitness:read";
        if(Set.of("add_skill","save_learning_source","log_learning","set_source_progress").contains(name))return "learning:write";if(name.equals("read_learning"))return "learning:read";
        if(INTERACTIVE.contains(name))return "interactive:request";
        if(name.equals("get_diagnostics"))return "diagnostics:read";
        if(name.equals("discover_addons"))return "";
        throw new IllegalArgumentException("Tool lacks an external-access declaration");
    }
    public static Set<String> scopes()throws JSONException{Set<String> all=new TreeSet<>();all.add("models:invoke");all.add("location:read");for(JSONObject tool:definitions().values()){String name=tool.getString("name"),scope=scope(name);if(!scope.isEmpty()&&!INTERACTIVE.contains(name))all.add(scope);}return all;}
    public static Map<String,JSONObject> definitions()throws JSONException{
        Map<String,JSONObject> tools=new LinkedHashMap<>();JSONArray variants=ToolCatalog.schema().getJSONObject("properties").getJSONObject("actions").getJSONObject("items").getJSONArray("anyOf");
        for(int i=0;i<variants.length();i++){
            JSONObject properties=variants.getJSONObject(i).getJSONObject("properties");String name=properties.getJSONObject("tool").getJSONArray("enum").getString(0);scope(name);
            JSONObject schema=new JSONObject(properties.getJSONObject("args").toString());JSONObject fields=schema.getJSONObject("properties");JSONArray required=schema.optJSONArray("required");if(required==null){required=new JSONArray();schema.put("required",required);}
            fields.put("request_id",new JSONObject().put("type","string")).put("user_text",new JSONObject().put("type","string"));required.put("request_id").put("user_text");
            if(Set.of("read_profile","read_checkins").contains(name)){fields.getJSONObject("limit").put("minimum",1).put("maximum",name.equals("read_profile")?40:8);fields.getJSONObject("cursor").put("description","Empty for the first page; then use next_cursor until empty.");}
            if(name.equals("read_checkins"))fields.getJSONObject("days").put("minimum",1).put("maximum",366);
            if(name.equals("edit_agent_document")){fields.put("document_revision",new JSONObject().put("type","string"));required.put("document_revision");}
            tools.put(name,new JSONObject().put("name",name).put("description","Simplify "+name.replace('_',' ')+". Requires "+scope(name)+". request_id is a stable UUID for retries; user_text supplies the exact authorized user account, never model-invented facts.")
                .put("inputSchema",schema).put("annotations",new JSONObject().put("readOnlyHint",scope(name).endsWith(":read")||name.equals("web_search")).put("destructiveHint",Set.of("delete_task","delete_location_plan","delete_reflection","edit_agent_document","update_profile","set_preference","set_life_preference","set_agent_profile","set_source_progress").contains(name)).put("openWorldHint",name.contains("calendar")||name.equals("web_search"))));
        }
        JSONObject empty=new JSONObject().put("type","object").put("properties",new JSONObject()).put("additionalProperties",false);
        tools.put("discover_addons",new JSONObject().put("name","discover_addons").put("description","Discover Simplify features, planned add-ons and connection requirements. No personal data or activation.").put("inputSchema",empty).put("annotations",new JSONObject().put("readOnlyHint",true)));
        JSONObject diagnosticSchema=new JSONObject().put("type","object").put("properties",new JSONObject().put("cursor",new JSONObject().put("type","string")).put("limit",new JSONObject().put("type","integer").put("minimum",1).put("maximum",30))).put("additionalProperties",false);
        tools.put("get_diagnostics",new JSONObject().put("name","get_diagnostics").put("description","Read paged redacted local failure metadata, newest page first. Requires diagnostics:read. Optional cursor/limit; no raw conversations, tokens or photos.").put("inputSchema",diagnosticSchema).put("annotations",new JSONObject().put("readOnlyHint",true)));
        return tools;
    }
    public static JSONObject addons()throws JSONException{
        Map<String,JSONArray> supported=new HashMap<>();for(String tool:definitions().keySet()){String scope=scope(tool);if(scope.isEmpty()||INTERACTIVE.contains(tool))continue;String owner=switch(scope.split(":")[0]){case "reminders"->"reminders";case "calendar"->"calendar";case "activity","social","routines","mood","checkins","reviews"->"checkins";case "profile","coach","documents"->"documents";case "reflections"->"reflections";case "updates"->"updates";case "food"->"food";case "fitness"->"fitness";case "learning"->"learning";case "web"->"web_search";case "diagnostics"->"diagnostics";default->throw new IllegalArgumentException("Tool lacks an add-on declaration");};supported.computeIfAbsent(owner,key->new JSONArray()).put(tool);}
        JSONArray addons=new JSONArray();for(String name:List.of("reminders","calendar","checkins","documents","reflections","updates","food","fitness","learning","photos","music","local_ai","web_search","diagnostics","agent_connections")){
            String status=Set.of("music").contains(name)?"planned":Set.of("food","fitness","learning","photos","local_ai","updates","reflections","web_search").contains(name)?"draft":"implemented";
            JSONArray tools=supported.getOrDefault(name,new JSONArray());addons.put(new JSONObject().put("id",name).put("status",status).put("activation","explicit_user_request").put("activation_tool",JSONObject.NULL).put("headless",tools.length()>0).put("headless_coverage",tools.length()>0?"listed_tools_only":"not_available").put("tools",tools).put("requirements","Explicit scoped approval and feature/device readiness. Discovering this entry does not activate it."));
        }
        return new JSONObject().put("catalog_version",1).put("addons",addons).put("transport","android_messenger").put("protocol_versions",new JSONArray().put("2025-11-25").put("2025-06-18").put("2025-03-26"))
            .put("connection","User-approved, certificate-pinned read/write scopes. Discovery does not grant access. Native MCP adapter required; arbitrary installed apps are not automatically compatible.");
    }
}
