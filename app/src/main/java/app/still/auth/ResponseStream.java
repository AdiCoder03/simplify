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
        SortedMap<Integer,JSONObject> completedItems=new TreeMap<>();SortedMap<Integer,JSONArray> citations=new TreeMap<>();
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
            if(type.equals("response.output_item.done")){
                int index=payload.getInt("output_index");if(index<0||index>MAX_INDEX)throw new IOException("Invalid completed output index");
                JSONObject item=payload.getJSONObject("item"),prior=completedItems.get(index);if(prior!=null&&!prior.optString("id").equals(item.optString("id")))throw new IOException("Conflicting completed output IDs");completedItems.put(index,item);
            }
            if(type.equals("response.output_text.annotation.added")){
                int outputIndex=payload.getInt("output_index"),contentIndex=payload.getInt("content_index"),annotationIndex=payload.optInt("annotation_index");
                if(outputIndex<0||outputIndex>MAX_INDEX||contentIndex<0||contentIndex>MAX_INDEX||annotationIndex<0||annotationIndex>MAX_INDEX)throw new IOException("Invalid citation index");
                citations.computeIfAbsent(outputIndex*(MAX_INDEX+1)+contentIndex,k->new JSONArray()).put(annotationIndex,payload.getJSONObject("annotation"));
            }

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
                for(var item:completedItems.entrySet()){JSONObject target=output.optJSONObject(item.getKey());if(target==null)output.put(item.getKey(),item.getValue());else mergeMissing(target,item.getValue());}
                // Inspect terminal and streamed refusals before filling missing text.

                rejectRefusals(output);
                for(var entry:parts.entrySet()) {
                    int outputIndex=entry.getKey()/(MAX_INDEX+1),contentIndex=entry.getKey()%(MAX_INDEX+1);
                    JSONObject message=output.optJSONObject(outputIndex);
                    if(message==null){message=new JSONObject().put("type","message").put("role","assistant");output.put(outputIndex,message);}
                    if(!message.optString("type").equals("message"))throw new IOException("Conflicting AI output indexes.");
                    JSONArray content=message.optJSONArray("content");
                    if(content==null){content=new JSONArray();message.put("content",content);}
                    JSONObject part=content.optJSONObject(contentIndex);
                    if(part==null)content.put(contentIndex,new JSONObject().put("type","output_text").put("text",entry.getValue().toString()));
                    else if(part.optString("type").equals("output_text")&&part.optString("text").isEmpty())part.put("text",entry.getValue().toString());
                    else if(!part.optString("type").equals("output_text"))throw new IOException("Conflicting AI content indexes.");
                }
                for(var entry:citations.entrySet()){
                    JSONObject message=output.optJSONObject(entry.getKey()/(MAX_INDEX+1));if(message==null||!message.optString("type").equals("message"))throw new IOException("Citation has no completed message");
                    JSONArray content=message.optJSONArray("content");JSONObject part=content==null?null:content.optJSONObject(entry.getKey()%(MAX_INDEX+1));if(part==null||!part.optString("type").equals("output_text"))throw new IOException("Citation has no completed text");
                    JSONArray annotations=part.optJSONArray("annotations");if(annotations==null){annotations=new JSONArray();part.put("annotations",annotations);}for(int i=0;i<entry.getValue().length();i++){JSONObject a=entry.getValue().optJSONObject(i);if(a==null)continue;boolean duplicate=false;for(int j=0;j<annotations.length();j++)if(a.toString().equals(String.valueOf(annotations.opt(j))))duplicate=true;if(!duplicate&&annotations.length()<128)annotations.put(a);}
                }
                text(response);return response;
            }
        }
        throw new IOException("The AI connection ended before the response completed. No actions were taken.");
    }
    private static void mergeMissing(JSONObject target,JSONObject fallback)throws Exception{
        if(target.has("id")&&fallback.has("id")&&!target.optString("id").equals(fallback.optString("id")))throw new IOException("Conflicting terminal output IDs");
        if(target.has("type")&&fallback.has("type")&&!target.optString("type").equals(fallback.optString("type")))throw new IOException("Conflicting terminal output types");
        for(Iterator<String> keys=fallback.keys();keys.hasNext();){String key=keys.next();Object value=fallback.get(key),existing=target.opt(key);if(existing==null||existing==JSONObject.NULL||existing instanceof String&&((String)existing).isEmpty()){target.put(key,value);continue;}
            if(existing instanceof JSONObject&&value instanceof JSONObject)mergeMissing((JSONObject)existing,(JSONObject)value);
            else if(existing instanceof JSONArray&&value instanceof JSONArray){JSONArray a=(JSONArray)existing,b=(JSONArray)value;for(int i=0;i<b.length();i++){Object old=a.opt(i),next=b.opt(i);if(old==null||old==JSONObject.NULL)a.put(i,next);else if(old instanceof JSONObject&&next instanceof JSONObject)mergeMissing((JSONObject)old,(JSONObject)next);}}
        }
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
