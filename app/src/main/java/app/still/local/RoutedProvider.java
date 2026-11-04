package app.still.local;
import android.content.Context;
import app.still.agent.*;
import app.still.auth.*;
import java.util.*;
/** Local routing when battery permits; no partial model output reaches the action executor. */
public final class RoutedProvider implements PlanningProvider{
 private final Context context;public RoutedProvider(Context c){context=c;}
 public AgentPlan plan(PlanningContext snapshot)throws Exception{LocalModel local=new LocalModel(context);ChatGptAccount account=ChatGptAccount.get(context);boolean canLocal=local.installed()&&local.allowed()&&context.getSharedPreferences("local_model",0).getBoolean("enabled",true);boolean online=account.connected();String failure="";
 if(canLocal&&online)try{online=local.useOnline(snapshot.message);}catch(Exception ignored){app.simplify.diagnostics.FailureLog.capture("RoutedProvider","catch_1",ignored);online=true;}
 if(online)try{AgentPlan plan=new ChatGptProvider(account,HttpsTransport.system()).plan(snapshot);status("ChatGPT online","");return plan;}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("RoutedProvider","catch_2",e);failure=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();status("Online unavailable",failure);}
 try{if(snapshot.message.toLowerCase(Locale.ROOT).matches("(?s).*(remind me|set (a |an )?(alarm|reminder)|in \\d+ (minutes|hours)).*")){AgentPlan plan=new OfflinePlanningProvider().plan(snapshot);status("Local reminder tools",failure);return plan;}}catch(Exception ignored){app.simplify.diagnostics.FailureLog.capture("RoutedProvider","catch_3",ignored);}
 if(canLocal)try{String answer=local.generate("You are a calm, practical personal assistant. Reply briefly and kindly. You have no web, photo understanding or action execution in this reply. Never claim to create reminders or save records. Help with a small feasible next step; admit uncertainty. Do not invent personal facts. The user-authorized update capture happens separately.",snapshot.message,192);status("On-device Qwen",failure);return new AgentPlan(List.of(),answer.substring(0,Math.min(3000,answer.length())),List.of());}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("RoutedProvider","catch_4",e);failure=failure.isBlank()?e.getMessage():failure;}
 status("Basic local tools",failure);return new AgentPlan(List.of(),"Your notes and basic local tools remain available. "+(failure.isBlank()?"Connect an online model for this request.":"The online model could not complete this request. "+failure)+(local.battery()<30?" Local AI is paused below 30% battery.":!local.installed()?" Install the lightweight local model in AI settings for offline conversations.":""),List.of());}
 private void status(String route,String reason){context.getSharedPreferences("model_route",0).edit().putString("route",route).putString("reason",reason==null?"":reason).putLong("at",System.currentTimeMillis()).apply();}
}
