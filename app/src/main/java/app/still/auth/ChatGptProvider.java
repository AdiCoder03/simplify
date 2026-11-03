package app.still.auth;

import app.still.agent.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

public final class ChatGptProvider implements PlanningProvider {
    private final AccountSession account; private final HttpsTransport transport;
    public ChatGptProvider(AccountSession account,HttpsTransport transport) { this.account=account; this.transport=transport; }
    public List<String[]> models() throws Exception {
        JSONObject response=HttpsTransport.json(transport,"GET","https://api.openai.com/v1/models",Map.of("Authorization","Bearer "+account.accessToken()),null);
        JSONArray models=response.getJSONArray("models"); List<String[]> result=new ArrayList<>();
        for(int i=0;i<models.length();i++) { JSONObject model=models.getJSONObject(i); if(model.optString("visibility").equals("list")) result.add(new String[]{model.getString("slug"),model.optString("display_name",model.getString("slug"))}); }
        if(result.isEmpty()) throw new IllegalStateException("No models are available for this ChatGPT connection."); return result;
    }
    public AgentPlan plan(PlanningContext context) throws Exception {
        String model=account.selectedModel(); if(model.isEmpty()) { model=models().get(0)[0]; account.selectModel(model); }
        JSONObject format=new JSONObject().put("type","json_schema").put("name","simplify_plan").put("strict",true).put("schema",ToolCatalog.schema());
        JSONObject body=new JSONObject().put("model",model).put("store",false).put("stream",true).put("instructions",ToolCatalog.INSTRUCTIONS)
            .put("input",new JSONArray().put(new JSONObject().put("role","user").put("content",context.json().toString())))
            .put("text",new JSONObject().put("format",format));
        Map<String,String> headers=Map.of("Authorization","Bearer "+account.accessToken(),"Content-Type","application/json","Accept","text/event-stream");
        try(HttpsTransport.Reply reply=transport.send("POST","https://api.openai.com/v1/responses",headers,body.toString().getBytes(StandardCharsets.UTF_8))) {
            if(reply.status<200||reply.status>=300) throw new HttpsTransport.ServiceException(reply.status,"");
            return AgentPlan.parse(ResponseStream.read(reply.body));
        }
    }
}
