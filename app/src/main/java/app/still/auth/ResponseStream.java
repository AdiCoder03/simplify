package app.still.auth;

import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Partial streaming output can never trigger an action. Only response.completed is accepted. */
public final class ResponseStream {
    public static String read(InputStream stream) throws Exception {
        return text(completed(stream));
    }
    public static JSONObject completed(InputStream stream) throws Exception {
        BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8)); String line; StringBuilder data=new StringBuilder(); int total=0; long deadline=System.currentTimeMillis()+120000;
        while((line=reader.readLine())!=null) {
            if(Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if((total+=line.length())>1_048_576||line.length()>262144||System.currentTimeMillis()>deadline) throw new IOException("The AI response exceeded its limit.");
            if(line.startsWith("data:")) { if(data.length()>0) data.append('\n'); data.append(line.substring(5).trim()); }
            else if(line.isEmpty()&&data.length()>0) {
                String event=data.toString(); data.setLength(0); if(event.equals("[DONE]")) break;
                JSONObject payload=new JSONObject(event); String type=payload.optString("type","");
                if(type.equals("response.failed")||type.equals("response.incomplete")||type.equals("error")) {
                    JSONObject response=payload.optJSONObject("response"),error=response==null?payload.optJSONObject("error"):response.optJSONObject("error");
                    String code=error==null?"":error.optString("code",""); throw new HttpsTransport.ServiceException(type.equals("response.incomplete")?422:code.startsWith("subscription_sharing_usage_")?429:502,code);
                }
                if(type.equals("response.completed")) {
                    JSONObject response=payload.getJSONObject("response"); if(!response.optString("status","completed").equals("completed")) throw new IOException("AI response is incomplete.");
                    text(response); return response;
                }
            }
        }
        throw new IOException("The AI connection ended before the response completed. No actions were taken.");
    }
    public static String text(JSONObject response) throws Exception {
        StringBuilder text=new StringBuilder(); JSONArray output=response.getJSONArray("output");
        for(int i=0;i<output.length();i++) { JSONObject item=output.getJSONObject(i); if(!item.optString("type").equals("message")) continue; JSONArray content=item.optJSONArray("content"); if(content==null) continue; for(int j=0;j<content.length();j++) { JSONObject part=content.getJSONObject(j); if(part.optString("type").equals("refusal")) throw new IOException("The model declined this request. No actions were taken."); if(part.optString("type").equals("output_text")) text.append(part.getString("text")); } }
        if(text.length()==0||text.length()>24000) throw new IOException("The model returned no usable completed plan."); return text.toString();
    }
}
