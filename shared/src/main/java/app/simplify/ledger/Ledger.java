package app.simplify.ledger;
import android.content.*;
import org.json.*;
import java.time.*;
import java.util.*;
/** Versioned per-module ledger. Separate collections, atomic request receipts, no network or background sync. */
public final class Ledger{
 private static final Object LOCK=new Object();private final SharedPreferences prefs;private final List<String> kinds;
 public Ledger(Context c,String name,String... kinds){prefs=c.getSharedPreferences(name,0);this.kinds=List.of(kinds);}
 public JSONObject read(){synchronized(LOCK){try{JSONObject r=new JSONObject(prefs.getString("data","{}"));if(r.optInt("version",1)!=1)throw new IllegalStateException("Unsupported ledger version");r.put("version",1);for(String kind:kinds)if(!r.has(kind))r.put(kind,new JSONArray());if(!r.has("receipts"))r.put("receipts",new JSONObject());return r;}catch(JSONException e){app.simplify.diagnostics.FailureLog.capture("Ledger","catch_1",e);throw new IllegalStateException("Records could not be read. Existing data was preserved.");}}}
 public interface Change{JSONObject apply(JSONObject state)throws Exception;}
 public JSONObject change(String id,Change action)throws Exception{UUID.fromString(id);synchronized(LOCK){JSONObject r=read();if(r.getJSONObject("receipts").has(id))return r.getJSONObject("receipts").getJSONObject(id);JSONObject result=action.apply(r);r.getJSONObject("receipts").put(id,result);if(r.toString().length()>6_000_000)throw new IllegalStateException("Local storage is full. Existing records were kept.");if(!prefs.edit().putString("data",r.toString()).commit())throw new IllegalStateException("Could not save records");return result;}}
 public static JSONObject put(JSONObject root,String kind,JSONObject data)throws JSONException{String id=data.optString("id");if(id.isBlank())id=UUID.randomUUID().toString();UUID.fromString(id);data.put("id",id).put("updated_at",OffsetDateTime.now().toString());JSONArray old=root.getJSONArray(kind),next=new JSONArray();for(int i=0;i<old.length();i++)if(!old.getJSONObject(i).optString("id").equals(id))next.put(old.get(i));next.put(data);root.put(kind,next);return data;}
 public static JSONObject found(JSONObject root,String kind,String id)throws JSONException{JSONArray a=root.getJSONArray(kind);for(int i=0;i<a.length();i++)if(a.getJSONObject(i).optString("id").equals(id))return a.getJSONObject(i);throw new IllegalArgumentException("Record not found");}
 public static void remove(JSONObject root,String kind,String id)throws JSONException{JSONArray a=root.getJSONArray(kind),b=new JSONArray();for(int i=0;i<a.length();i++)if(!a.getJSONObject(i).optString("id").equals(id))b.put(a.get(i));root.put(kind,b);}
 public static String text(JSONObject data,String key,int max)throws JSONException{String value=data.getString(key).trim();if(value.isBlank()||value.length()>max)throw new IllegalArgumentException("Enter a valid "+key.replace('_',' '));return value;}
 public static String date(JSONObject data)throws JSONException{LocalDate date=LocalDate.parse(data.getString("date"));if(date.isAfter(LocalDate.now())||date.isBefore(LocalDate.now().minusYears(10)))throw new IllegalArgumentException("Choose an actual date within the past ten years");return date.toString();}
}
