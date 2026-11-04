package app.simplify.diagnostics;

import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.function.LongSupplier;

/** Local metadata only. Never persist Throwable messages, arguments, URLs, tokens or file paths. */
public final class FailureJournal {
    public static final int LIMIT=200;
    public static final long RETENTION=14L*24*60*60*1000;
    private static final Object LOCK=new Object();
    private final AtomicFile file;private final LongSupplier clock;
    private JSONObject pending;private boolean persistenceFailed;
    public FailureJournal(File path){this(path,System::currentTimeMillis);}
    public FailureJournal(File path,LongSupplier clock){file=new AtomicFile(path);this.clock=clock;}
    private static String identifier(String value){return value!=null&&value.matches("[a-zA-Z0-9_.$:-]{1,180}")?value:"unknown";}
    public static JSONObject event(String component,String operation,String code,Throwable failure,String correlation,long now)throws JSONException {
        String request="";try{request=UUID.fromString(correlation).toString();}catch(Exception absent){/* Never copy arbitrary correlation text. */}
        JSONArray frames=new JSONArray();if(failure!=null){StackTraceElement[] trace=failure.getStackTrace();for(int i=0;i<Math.min(8,trace.length);i++)frames.put(identifier(trace[i].getClassName()+"."+trace[i].getMethodName())+":"+trace[i].getLineNumber());}
        return new JSONObject().put("id",UUID.randomUUID().toString()).put("at",now).put("component",identifier(component))
            .put("operation",identifier(operation)).put("code",identifier(code)).put("exception_type",failure==null?"Failure":identifier(failure.getClass().getName()))
            .put("frames",frames).put("correlation_id",request);
    }
    private JSONObject fresh()throws JSONException{return new JSONObject().put("version",1).put("events",new JSONArray()).put("dropped",0);}
    private JSONObject load()throws Exception {
        if(pending!=null)return new JSONObject(pending.toString());
        if(!file.getBaseFile().exists()&&!new File(file.getBaseFile()+".bak").exists())return fresh();
        try(InputStream input=file.openRead();ByteArrayOutputStream bytes=new ByteArrayOutputStream()) {
            byte[] buffer=new byte[4096];int n;while((n=input.read(buffer))>0){if(bytes.size()+n>512000)throw new IOException("Diagnostics exceeded storage bound");bytes.write(buffer,0,n);}
            JSONObject root=new JSONObject(bytes.toString("UTF-8"));if(root.getInt("version")!=1)throw new IOException("Unsupported diagnostic version");JSONArray entries=root.getJSONArray("events"),safe=new JSONArray();
            for(int i=0;i<entries.length();i++){JSONObject entry=entries.getJSONObject(i);String id=UUID.fromString(entry.getString("id")).toString(),correlation="";try{correlation=UUID.fromString(entry.optString("correlation_id")).toString();}catch(Exception absent){/* diagnostics:expected missing safe correlation */}
                JSONArray frames=new JSONArray(),source=entry.optJSONArray("frames");if(source!=null)for(int j=0;j<Math.min(8,source.length());j++)frames.put(identifier(source.optString(j)));
                safe.put(new JSONObject().put("id",id).put("at",entry.getLong("at")).put("component",identifier(entry.optString("component"))).put("operation",identifier(entry.optString("operation"))).put("code",identifier(entry.optString("code"))).put("exception_type",identifier(entry.optString("exception_type"))).put("frames",frames).put("correlation_id",correlation));}
            return new JSONObject().put("version",1).put("events",safe).put("dropped",Math.max(0,root.optInt("dropped")));
        }catch(Exception corrupt){JSONObject root=fresh();root.getJSONArray("events").put(event("diagnostics","read","log_recovered",corrupt,"",clock.getAsLong()));return root;}
    }
    private void bound(JSONObject root)throws JSONException {
        JSONArray before=root.getJSONArray("events"),after=new JSONArray();long cutoff=clock.getAsLong()-RETENTION;int dropped=root.optInt("dropped");
        for(int i=0;i<before.length();i++){JSONObject entry=before.optJSONObject(i);if(entry==null||entry.optLong("at")<cutoff||i<before.length()-LIMIT)dropped++;else after.put(entry);}
        root.put("events",after).put("dropped",dropped);
        while(root.toString().length()>384000&&after.length()>0){after.remove(0);root.put("dropped",++dropped);}
    }
    private void persist(JSONObject root)throws Exception {
        FileOutputStream output=null;
        try{output=file.startWrite();output.write(root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));file.finishWrite(output);pending=null;persistenceFailed=false;}
        catch(Exception failure){if(output!=null)file.failWrite(output);pending=root;persistenceFailed=true;throw failure;}
    }
    public String record(String component,String operation,String code,Throwable failure,String correlation) {
        synchronized(LOCK){try{JSONObject root=load(),entry=event(component,operation,code,failure,correlation,clock.getAsLong());root.getJSONArray("events").put(entry);bound(root);try{persist(root);}catch(Exception disk){android.util.Log.e("SimplifyFailure","diagnostics.persistence_failed");}return entry.getString("id");}
            catch(Throwable loggingFailure){persistenceFailed=true;android.util.Log.e("SimplifyFailure","diagnostics.capture_failed");return "";}}
    }
    public JSONObject read() {
        synchronized(LOCK){try{JSONObject root=load();bound(root);try{persist(root);}catch(Exception disk){android.util.Log.e("SimplifyFailure","diagnostics.persistence_failed");}return new JSONObject(root.toString()).put("persistence_failed",persistenceFailed);}
            catch(Exception unavailable){try{return fresh().put("persistence_failed",true);}catch(JSONException impossible){throw new IllegalStateException(impossible);}}}
    }
    public boolean clear(){synchronized(LOCK){try{JSONObject previous=load();try{persist(fresh());return true;}catch(Exception failure){pending=previous;persistenceFailed=true;android.util.Log.e("SimplifyFailure","diagnostics.clear_failed");return false;}}catch(Exception failure){android.util.Log.e("SimplifyFailure","diagnostics.clear_failed");return false;}}}
}
