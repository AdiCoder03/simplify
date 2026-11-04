package app.still.integrations;
import app.simplify.diagnostics.FailureLog;
import org.json.*;
import java.util.*;
/** MCP JSON-RPC core over an identity-aware Android custom transport; not an HTTP/OAuth server. */
public final class McpSession {
    public interface Access { boolean allows(String scope); boolean ready(String tool); JSONObject execute(String tool,JSONObject args)throws Exception; }
    private final Access access;private boolean initializing,initialized;
    public McpSession(Access access){this.access=access;}
    private JSONObject error(Object id,int code,String message)throws JSONException{return new JSONObject().put("jsonrpc","2.0").put("id",id==null?JSONObject.NULL:id).put("error",new JSONObject().put("code",code).put("message",message));}
    public synchronized JSONObject handle(String raw){Object id=null;
        try{
            if(raw==null||raw.length()>64000)throw new IllegalArgumentException("Request limit");JSONObject request;
            try{JSONTokener input=new JSONTokener(raw);Object value=input.nextValue();if(input.nextClean()!=0)throw new JSONException("Trailing JSON data");if(!(value instanceof JSONObject))return rejected(null,-32600,"A single request object is required");request=(JSONObject)value;}catch(JSONException malformed){FailureLog.capture("mcp","parse",malformed);return error(null,-32700,"Invalid JSON");}
            if(!request.optString("jsonrpc").equals("2.0")||!(request.opt("method") instanceof String))return rejected(null,-32600,"Invalid request");
            boolean notification=!request.has("id");id=request.opt("id");
            if(!notification&&(!(id instanceof String)&&!(id instanceof Number)||id instanceof String&&((String)id).length()>128||id instanceof Number&&(!Double.isFinite(((Number)id).doubleValue())||((Number)id).doubleValue()!=Math.rint(((Number)id).doubleValue()))))return rejected(null,-32600,"Invalid request id");
            String method=request.getString("method");JSONObject params=request.optJSONObject("params");if(request.has("params")&&params==null)return notification?null:rejected(id,-32602,"Invalid parameters");if(params==null)params=new JSONObject();
            if(notification){if(method.equals("notifications/initialized")&&initializing){initialized=true;initializing=false;}else if(!method.equals("notifications/cancelled"))FailureLog.signal("mcp","notification","ignored_notification",null,"");return null;}
            JSONObject result;
            if(method.equals("initialize")){
                if(initializing||initialized)return rejected(id,-32600,"Already initialized");String requested=params.getString("protocolVersion");params.getJSONObject("capabilities");JSONObject client=params.getJSONObject("clientInfo");if(client.getString("name").isBlank()||client.getString("version").isBlank())return rejected(id,-32602,"Client identity metadata required");
                String version=Set.of("2025-11-25","2025-06-18","2025-03-26").contains(requested)?requested:"2025-11-25";initializing=true;
                result=new JSONObject().put("protocolVersion",version).put("serverInfo",new JSONObject().put("name","simplify").put("version","1.0"))
                    .put("capabilities",new JSONObject().put("tools",new JSONObject().put("listChanged",false))).put("instructions","Discover add-ons first. Only approved, ready tools are listed. Use stable request UUIDs and exact user-authorized words; no purchase/payment or generic phone-control capability.");
            }else if(method.equals("ping"))result=new JSONObject();
            else if(!initialized)return rejected(id,-32000,"Initialize the connection first");
            else if(method.equals("tools/list")){
                if(params.has("cursor"))return rejected(id,-32602,"Pagination cursor not supported");JSONArray tools=new JSONArray();for(var entry:CapabilityCatalog.definitions().entrySet())if(allowed(entry.getKey()))tools.put(entry.getValue());result=new JSONObject().put("tools",tools);
            }else if(method.equals("tools/call")){
                String name=params.getString("name");JSONObject definition=CapabilityCatalog.definitions().get(name);if(definition==null)return rejected(id,-32602,"Unknown tool");
                if(!allowed(name))return rejected(id,-32001,"Tool access is not approved or available");JSONObject args=params.optJSONObject("arguments");if(args==null)args=new JSONObject();
                SchemaCheck.validate(definition.getJSONObject("inputSchema"),args);
                try{JSONObject output=name.equals("discover_addons")?CapabilityCatalog.addons():access.execute(name,new JSONObject(args.toString()));String text=output.toString();if(text.length()>90000)throw new IllegalStateException("Tool response limit; request a narrower result");result=new JSONObject().put("content",new JSONArray().put(new JSONObject().put("type","text").put("text",text))).put("structuredContent",output).put("isError",false);}
                catch(Exception failure){String correlation=FailureLog.signal("mcp","execute","tool_failed",failure,args.optString("request_id"));String code=failure instanceof SecurityException?"access_required":failure instanceof IllegalArgumentException?"validation_failed":"operation_not_confirmed";String advice=code.equals("access_required")?"Review the connection’s feature/model-use permissions.":code.equals("validation_failed")?"Check the tool schema, dates and saved identifiers.":"Refresh the saved state or retry with the same request_id.";result=new JSONObject().put("content",new JSONArray().put(new JSONObject().put("type","text").put("text","The tool did not confirm completion. "+advice+" Failure: "+correlation))).put("structuredContent",new JSONObject().put("error",code).put("failure_id",correlation)).put("isError",true);}
            }else return rejected(id,-32601,"Method not supported");
            return new JSONObject().put("jsonrpc","2.0").put("id",id).put("result",result);
        }catch(Exception failure){FailureLog.capture("mcp","request",failure);try{return error(id,-32602,"Invalid request parameters");}catch(JSONException impossible){FailureLog.capture("mcp","error_response",impossible);return null;}}
    }
    private boolean allowed(String name){String scope=CapabilityCatalog.scope(name);return scope.isEmpty()||access.allows(scope)&&access.ready(name)&&!CapabilityCatalog.INTERACTIVE.contains(name);}
    private JSONObject rejected(Object id,int code,String message)throws JSONException{FailureLog.signal("mcp","request","request_rejected",null,"");return error(id,code,message);}
}
