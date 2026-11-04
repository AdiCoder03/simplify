package app.still.integrations;
import android.app.Service;
import android.content.Intent;
import android.os.*;
import app.simplify.diagnostics.FailureLog;
import org.json.*;
import java.util.*;

/** Discoverable, UI-independent MCP custom transport. Android supplies the unforgeable calling UID. */
public final class AgentMcpService extends Service {
    public static final String ACTION="app.simplify.AGENT_MCP",COMPONENT="app.still.integrations.AgentMcpService";
    private volatile boolean closing;private final HandlerThread worker=new HandlerThread("simplify-mcp");private Messenger endpoint;private Handler dispatcher;
    private final Map<IBinder,Entry> sessions=new LinkedHashMap<>();private final Map<Integer,long[]> rates=new LinkedHashMap<>();
    private static final class Entry{final int uid;final McpSession session;final IBinder.DeathRecipient death;Entry(int uid,McpSession session,IBinder.DeathRecipient death){this.uid=uid;this.session=session;this.death=death;}}
    @Override public void onCreate(){super.onCreate();worker.start();dispatcher=new Handler(worker.getLooper()){@Override public void handleMessage(Message request){handle(request);}};endpoint=new Messenger(dispatcher);}
    private void handle(Message message){
        try{
            if(closing)throw new IllegalStateException("Service closing");if(message.replyTo==null)throw new IllegalArgumentException("Reply channel missing");int uid=message.sendingUid;if(uid<0)throw new SecurityException("Caller identity unavailable");
            long now=System.currentTimeMillis();long[] rate=rates.computeIfAbsent(uid,k->new long[]{now,0});if(now-rate[0]>60000){rate[0]=now;rate[1]=0;}if(++rate[1]>120)throw new SecurityException("Request rate limit");if(rates.size()>100)rates.remove(rates.keySet().iterator().next());
            Bundle data=message.getData();if(data.getInt("transport_version")!=1)throw new IllegalArgumentException("Transport version mismatch");String raw=data.getString("jsonrpc");if(raw==null||raw.length()>64000)throw new IllegalArgumentException("Request too large");
            IBinder channel=message.replyTo.getBinder();Entry entry=sessions.get(channel);
            if(entry==null){if(sessions.size()>=32){IBinder oldest=sessions.keySet().iterator().next();Entry evicted=sessions.remove(oldest);oldest.unlinkToDeath(evicted.death,0);}IBinder key=channel;IBinder.DeathRecipient death=()->dispatcher.post(()->sessions.remove(key));channel.linkToDeath(death,0);entry=new Entry(uid,new McpSession(new ExternalToolGateway(this,uid)),death);sessions.put(channel,entry);}
            if(entry.uid!=uid)throw new SecurityException("Reply channel identity mismatch");JSONObject response=entry.session.handle(raw);
            if(response!=null){if(response.toString().length()>220000)throw new IllegalStateException("Transport response limit");Message reply=Message.obtain();Bundle payload=new Bundle();payload.putInt("transport_version",1);payload.putString("jsonrpc",response.toString());reply.setData(payload);message.replyTo.send(reply);}
        }catch(Exception failure){String id=FailureLog.capture("agent_transport","request",failure);if(message.replyTo!=null)try{Message response=Message.obtain();Bundle payload=new Bundle();payload.putInt("transport_version",1);payload.putString("transport_error","Request was not accepted. Failure: "+id);response.setData(payload);message.replyTo.send(response);}catch(Exception delivery){FailureLog.capture("agent_transport","reply",delivery);}}
    }
    @Override public IBinder onBind(Intent intent){return endpoint.getBinder();}
    @Override public void onDestroy(){closing=true;dispatcher.post(()->{for(var entry:sessions.entrySet())try{entry.getKey().unlinkToDeath(entry.getValue().death,0);}catch(Exception failure){FailureLog.capture("agent_transport","cleanup",failure);}sessions.clear();rates.clear();worker.quitSafely();});super.onDestroy();}
}
