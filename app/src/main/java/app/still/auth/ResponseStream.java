package app.still.auth;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Streaming text is untrusted until a successful terminal completion. */
public final class ResponseStream {
    private static final int MAX_TEXT=24000;
    private static final int MAX_INDEX=127;
    public static String read(InputStream stream)throws Exception { return text(completed(stream)); }

    public static JSONObject completed(InputStream stream)throws Exception {
        BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8));
        StringBuilder data=new StringBuilder();
        SortedMap<Integer,StringBuilder> parts=new TreeMap<>();
        int total=0;long deadline=System.currentTimeMillis()+120000;boolean refusal=false;String line;
        while((line=reader.readLine())!=null) {
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            total+=line.length();
            if(total>1_048_576||line.length()>262144||System.currentTimeMillis()>deadline)
                throw new IOException("The AI response exceeded its limit.");
            if(line.startsWith("data:")) {
                if(data.length()>0)data.append('\n');
                data.append(line.substring(5).trim());
                continue;
            }
            if(!line.isEmpty()||data.length()==0)continue;
            String event=data.toString();data.setLength(0);
            if(event.equals("[DONE]"))break;
            JSONObject payload=new JSONObject(event);String type=payload.optString("type");
            if(Set.of("response.failed","response.incomplete","error").contains(type)) {
                JSONObject response=payload.optJSONObject("response");
                JSONObject error=response==null?payload.optJSONObject("error"):response.optJSONObject("error");
                String code=error==null?"":error.optString("code");
                throw new HttpsTransport.ServiceException(type.equals("response.incomplete")?422:code.startsWith("subscription_sharing_usage_")?429:502,code);
            }
            if(type.startsWith("response.refusal"))refusal=true;
            if(type.equals("response.output_text.delta")||type.equals("response.output_text.done")) {
                int output=payload.optInt("output_index"),content=payload.optInt("content_index");
                if(output<0||output>MAX_INDEX||content<0||content>MAX_INDEX)
                    throw new IOException("The AI response contained an invalid text index.");
                StringBuilder part=parts.computeIfAbsent(output*(MAX_INDEX+1)+content,k->new StringBuilder());
                if(type.endsWith(".done")){part.setLength(0);part.append(payload.optString("text"));}
                else part.append(payload.optString("delta"));
                if(parts.values().stream().mapToInt(StringBuilder::length).sum()>MAX_TEXT)
                    throw new IOException("The AI reply exceeded its text limit.");
            }
            if(type.equals("response.completed")) {
                JSONObject response=payload.getJSONObject("response");
                if(!response.optString("status","completed").equals("completed"))throw new IOException("AI response is incomplete.");
                if(refusal)throw refused();
                JSONArray output=response.optJSONArray("output");
                if(output==null){output=new JSONArray();response.put("output",output);}
                // Inspect terminal refusals before filling missing text. Keep tool/source metadata intact.
                rejectRefusals(output);
                for(var entry:parts.entrySet()) {
                    int outputIndex=entry.getKey()/(MAX_INDEX+1),contentIndex=entry.getKey()%(MAX_INDEX+1);
                    JSONObject message=output.optJSONObject(outputIndex);
                    if(message==null){message=new JSONObject().put("type","message").put("role","assistant");output.put(outputIndex,message);}
                    if(!message.optString("type").equals("message"))throw new IOException("Conflicting AI output indexes.");
                    JSONArray content=message.optJSONArray("content");
                    if(content==null){content=new JSONArray();message.put("content",content);}
                    JSONObject part=content.optJSONObject(contentIndex);
                    if(part==null||part.optString("type").equals("output_text")&&part.optString("text").isEmpty())
                        content.put(contentIndex,new JSONObject().put("type","output_text").put("text",entry.getValue().toString()));
                    else if(!part.optString("type").equals("output_text"))throw new IOException("Conflicting AI content indexes.");
                }
                text(response);return response;
            }
        }
        throw new IOException("The AI connection ended before the response completed. No actions were taken.");
    }
    private static IOException refused(){return new IOException("The model declined this request. No actions were taken.");}
    private static void rejectRefusals(JSONArray output)throws Exception {
        for(int i=0;i<output.length();i++) {
            JSONObject item=output.optJSONObject(i);if(item==null||!item.optString("type").equals("message"))continue;
            JSONArray content=item.optJSONArray("content");if(content==null)continue;
            for(int j=0;j<content.length();j++){JSONObject part=content.optJSONObject(j);if(part!=null&&part.optString("type").equals("refusal"))throw refused();}
        }
    }
    public static String text(JSONObject response)throws Exception {
        StringBuilder result=new StringBuilder();JSONArray output=response.getJSONArray("output");
        rejectRefusals(output);
        for(int i=0;i<output.length();i++) {
            JSONObject item=output.optJSONObject(i);if(item==null||!item.optString("type").equals("message"))continue;
            JSONArray content=item.optJSONArray("content");if(content==null)continue;
            for(int j=0;j<content.length();j++) {
                JSONObject part=content.optJSONObject(j);
                if(part!=null&&part.optString("type").equals("output_text"))result.append(part.getString("text"));
            }
        }
        if(result.length()==0||result.length()>MAX_TEXT)throw new IOException("The model returned no usable completed plan.");
        return result.toString();
    }
}
