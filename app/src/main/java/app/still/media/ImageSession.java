package app.still.media;
import java.util.*;
import org.json.*;
/** Memory-only temporary attachments. No URI, image bytes or base64 is journaled or placed in saved state. */
public final class ImageSession{
 private static final Map<String,Session> SESSIONS=new HashMap<>();public static final class Session{public final List<byte[]> images=new ArrayList<>();public final long created=System.currentTimeMillis();public JSONObject foodDraft;}
 public static synchronized String create(){purge();String id=UUID.randomUUID().toString();SESSIONS.put(id,new Session());return id;}
 public static synchronized Session get(String id){purge();return SESSIONS.get(id);}
 public static synchronized void add(String id,byte[] bytes){Session s=get(id);if(s==null)throw new IllegalStateException("Image session expired. Attach it again.");if(s.images.size()>=3||bytes.length>5*1024*1024)throw new IllegalArgumentException("Attach at most three images");s.images.add(bytes);}
 public static synchronized void remove(String id,int index){Session s=get(id);if(s!=null&&index>=0&&index<s.images.size())Arrays.fill(s.images.remove(index),(byte)0);}
 public static synchronized void clearImages(String id){Session s=SESSIONS.get(id);if(s!=null){for(byte[] bytes:s.images)Arrays.fill(bytes,(byte)0);s.images.clear();}}
 public static synchronized void discard(String id){clearImages(id);SESSIONS.remove(id);}
 public static synchronized JSONArray data(String id)throws JSONException{Session s=get(id);JSONArray images=new JSONArray();if(s!=null)for(byte[] bytes:s.images)images.put(new JSONObject().put("type","input_image").put("image_url","data:image/jpeg;base64,"+android.util.Base64.encodeToString(bytes,android.util.Base64.NO_WRAP)).put("detail","high"));return images;}
 private static void purge(){long now=System.currentTimeMillis();List<String> expired=new ArrayList<>();for(var entry:SESSIONS.entrySet())if(now-entry.getValue().created>15*60_000L)expired.add(entry.getKey());for(String id:expired)discard(id);while(SESSIONS.size()>4)discard(SESSIONS.keySet().iterator().next());}
 private ImageSession(){}
}
