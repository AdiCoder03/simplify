package app.simplify.verification;
import android.app.Instrumentation;
import app.still.integrations.*;
import app.simplify.diagnostics.*;
import app.still.life.*;
import java.time.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Synthetic tests only; getTargetContext is the isolated verification APK, never app.still. */
final class IntegrationChecks {
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static JSONObject rpc(String method,JSONObject params)throws Exception{return new JSONObject().put("jsonrpc","2.0").put("id",1).put("method",method).put("params",params);}
    private static void init(McpSession session)throws Exception{
        JSONObject response=session.handle(rpc("initialize",new JSONObject().put("protocolVersion","2025-11-25").put("clientInfo",new JSONObject().put("name","fixture").put("version","1")).put("capabilities",new JSONObject())).toString());
        check(response.getJSONObject("result").getString("protocolVersion").equals("2025-11-25"),"Version negotiation");
        check(session.handle("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}")==null,"Notification has no response");
    }
    private static JSONObject call(McpSession session,String name,JSONObject args)throws Exception{return session.handle(rpc("tools/call",new JSONObject().put("name",name).put("arguments",args)).toString());}
    private static final class Access implements McpSession.Access {
        final Set<String> scopes=new HashSet<>();boolean ready=true,fail;int calls;
        public boolean allows(String scope){return scopes.contains(scope);}public boolean ready(String tool){return ready;}
        public JSONObject execute(String name,JSONObject args)throws Exception{calls++;if(fail)throw new IOException("private note Bearer SECRET_TOKEN https://private.invalid/path");return new JSONObject().put("executed",name).put("receipt",args.optString("request_id"));}
    }
    private static void delete(File file){for(File candidate:List.of(file,new File(file+".bak"),new File(file+".new")))if(candidate.exists()&&!candidate.delete())throw new AssertionError("Fixture cleanup failed");}
    static List<String> run(Instrumentation runner)throws Exception {
        List<String> passed=new ArrayList<>();var context=runner.getTargetContext();
        Access access=new Access();McpSession session=new McpSession(access);
        check(session.handle(rpc("tools/list",new JSONObject()).toString()).getJSONObject("error").getInt("code")==-32000,"Cannot use tools before initialize");init(session);
        check(session.handle(rpc("ping",new JSONObject()).toString()).has("result"),"Ping works");
        check(session.handle("not json").getJSONObject("error").getInt("code")==-32700,"Malformed JSON rejected");
        check(session.handle("[]").getJSONObject("error").getInt("code")==-32600,"Batch is not a single request");
        check(session.handle("{}{}").getJSONObject("error").getInt("code")==-32700,"Trailing JSON rejected");
        passed.add("MCP lifecycle, version negotiation, ping and malformed requests");

        JSONArray initial=session.handle(rpc("tools/list",new JSONObject()).toString()).getJSONObject("result").getJSONArray("tools");
        check(initial.length()==1&&initial.getJSONObject(0).getString("name").equals("discover_addons"),"No personal tools without a grant");
        JSONObject catalog=call(session,"discover_addons",new JSONObject()).getJSONObject("result").getJSONObject("structuredContent");
        check(catalog.getJSONArray("addons").length()>=12&&!catalog.toString().contains("enabled")&&!catalog.toString().contains("personal note"),"Discovery contains public metadata only");
        boolean musicPlanned=false;for(int i=0;i<catalog.getJSONArray("addons").length();i++){JSONObject addon=catalog.getJSONArray("addons").getJSONObject(i);if(addon.getString("id").equals("music"))musicPlanned=addon.getString("status").equals("planned");}check(musicPlanned,"Unimplemented music not advertised ready");
        passed.add("Public add-on discovery reveals no personal records or enabled-state history");

        JSONObject read=new JSONObject().put("filter","open").put("request_id",UUID.randomUUID().toString()).put("user_text","");
        check(call(session,"list_tasks",read).has("error")&&access.calls==0,"Unauthorized calls do not execute");
        access.scopes.add("reminders:read");check(!call(session,"list_tasks",read).getJSONObject("result").getBoolean("isError")&&access.calls==1,"Approved direct call");
        access.scopes.clear();check(call(session,"list_tasks",read).has("error")&&access.calls==1,"Revocation applies to existing session");
        access.scopes.add("reminders:read");access.ready=false;check(call(session,"list_tasks",read).has("error"),"Unavailable feature is not executable");access.ready=true;
        passed.add("Scoped tool access, live revocation and unavailable-feature rejection");

        JSONObject invalid=new JSONObject(read.toString()).put("filter",7);check(call(session,"list_tasks",invalid).has("error"),"No numeric-to-string coercion");
        invalid=new JSONObject(read.toString()).put("shell","arbitrary");check(call(session,"list_tasks",invalid).has("error"),"Unexpected args rejected");
        check(call(session,"run_shell",new JSONObject()).has("error"),"No arbitrary execution tool");
        session.handle(new JSONObject().put("jsonrpc","2.0").put("method","tools/call").put("params",new JSONObject().put("name","list_tasks").put("arguments",read)).toString());
        check(access.calls==1,"A notification never executes a tool");
        passed.add("MCP strict arguments, unknown tools and no execution through notifications");

        access.fail=true;JSONObject failed=call(session,"list_tasks",read);check(failed.getJSONObject("result").getBoolean("isError")&&!failed.toString().contains("SECRET_TOKEN")&&!failed.toString().contains("private note"),"Execution failures are sanitized");
        for(var entry:CapabilityCatalog.definitions().entrySet()){check(entry.getValue().getJSONObject("inputSchema").getString("type").equals("object"),"Every tool has an object schema");CapabilityCatalog.scope(entry.getKey());}
        check(CapabilityCatalog.INTERACTIVE.contains("open_life_review"),"UI navigation is not silently used as execution");
        passed.add("Tool errors preserve confidentiality and every catalog tool has an access declaration");

        File file=new File(context.getCacheDir(),"failure_redaction_"+UUID.randomUUID()+".json");
        try{FailureJournal log=new FailureJournal(file);String secret="raw personal note SECRET_TOKEN";String id=log.record("private words","unsafe operation","https://private.invalid",new IOException(secret),secret);JSONObject snapshot=log.read();String stored=snapshot.toString();check(!stored.contains(secret)&&!stored.contains("SECRET_TOKEN")&&!stored.contains("private.invalid"),"Only metadata is stored");check(snapshot.getJSONArray("events").getJSONObject(0).getString("id").equals(id)&&snapshot.getJSONArray("events").getJSONObject(0).getString("correlation_id").isEmpty(),"Safe event ID and correlation");snapshot.put("unexpected_private_field",secret);snapshot.getJSONArray("events").getJSONObject(0).put("message",secret);try(FileOutputStream out=new FileOutputStream(file)){out.write(snapshot.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));}check(!new FailureJournal(file).read().toString().contains("SECRET_TOKEN"),"Loaded logs whitelist metadata fields");}finally{delete(file);}
        passed.add("Failure diagnostics exclude exception messages, secrets, URLs and arbitrary correlation text");

        file=new File(context.getCacheDir(),"failure_rotation_"+UUID.randomUUID()+".json");
        try{long[] now={1_800_000_000_000L};FailureJournal log=new FailureJournal(file,()->now[0]);for(int i=0;i<FailureJournal.LIMIT+5;i++)log.record("fixture","rotation","test",null,"");check(log.read().getJSONArray("events").length()==FailureJournal.LIMIT&&log.read().getInt("dropped")==5,"Bounded rotation");now[0]+=FailureJournal.RETENTION+1;log.record("fixture","after_retention","test",null,"");check(log.read().getJSONArray("events").length()==1,"Expired events removed");}finally{delete(file);}
        passed.add("Diagnostics count rotation and fourteen-day retention");

        file=new File(context.getCacheDir(),"failure_threads_"+UUID.randomUUID()+".json");
        try{FailureJournal log=new FailureJournal(file);ExecutorService workers=Executors.newFixedThreadPool(4);try{List<Future<?>> jobs=new ArrayList<>();for(int n=0;n<4;n++)jobs.add(workers.submit(()->{for(int i=0;i<10;i++)log.record("fixture","thread","test",null,"");}));for(Future<?> job:jobs)job.get(20,TimeUnit.SECONDS);}finally{workers.shutdownNow();}JSONArray events=log.read().getJSONArray("events");Set<String> ids=new HashSet<>();for(int i=0;i<events.length();i++)ids.add(events.getJSONObject(i).getString("id"));check(events.length()==40&&ids.size()==40,"Concurrent events preserved");}finally{delete(file);}
        passed.add("Concurrent diagnostic writes preserve events and IDs");

        file=new File(context.getCacheDir(),"failure_corrupt_"+UUID.randomUUID()+".json");
        try{try(FileOutputStream out=new FileOutputStream(file)){out.write("{malformed".getBytes(java.nio.charset.StandardCharsets.UTF_8));}FailureJournal log=new FailureJournal(file);check(log.read().getJSONArray("events").getJSONObject(0).getString("code").equals("log_recovered"),"Corrupt diagnostics recover with an explicit event");}finally{delete(file);}
        passed.add("Malformed diagnostic storage is recovered and recorded");

        file=new File(context.getCacheDir(),"failure_clear_"+UUID.randomUUID()+".json");
        try{FailureJournal log=new FailureJournal(file);log.record("fixture","clear","test",null,"");check(log.clear()&&log.read().getJSONArray("events").length()==0,"Explicit clear removes only diagnostic entries");}finally{delete(file);}
        passed.add("Explicit diagnostic clearing leaves a readable empty journal");

        File parent=new File(context.getCacheDir(),"failure_blocked_"+UUID.randomUUID());file=new File(parent,"events.json");
        try{try(FileOutputStream out=new FileOutputStream(parent)){out.write(1);}FailureJournal log=new FailureJournal(file);String id=log.record("fixture","disk_failure","test",null,"");check(!id.isEmpty()&&log.read().getBoolean("persistence_failed")&&log.read().getJSONArray("events").length()==1,"Failed persistence retains bounded memory event");check(parent.delete()&&parent.mkdir(),"Recover fixture storage");check(!log.read().getBoolean("persistence_failed")&&log.read().getJSONArray("events").length()==1,"Pending event persists after recovery");}finally{delete(file);if(parent.exists()&&!parent.delete())throw new AssertionError("Blocked fixture cleanup");}
        passed.add("Diagnostic disk failure does not escape and recovers pending metadata");

        Throwable sentinel=new IllegalStateException("not recorded private content");Throwable[] delegated={null};FailureLog.uncaughtHandler((thread,error)->delegated[0]=error).uncaughtException(Thread.currentThread(),sentinel);check(delegated[0]==sentinel,"Original crash reaches existing Android handler");
        passed.add("Uncaught-failure logging delegates the original crash without swallowing it");

        for(boolean scheduled:new boolean[]{false,true}){
            String component=(scheduled?"fixture_async_scheduled_":"fixture_async_submitted_")+UUID.randomUUID();ExecutorService executor=scheduled?DiagnosticExecutors.scheduled(component):DiagnosticExecutors.single(component);try{Future<?> task=scheduled?((ScheduledExecutorService)executor).schedule(()->{throw new IllegalStateException("PRIVATE_ASYNC_MESSAGE");},0,TimeUnit.MILLISECONDS):executor.submit(()->{throw new IllegalStateException("PRIVATE_ASYNC_MESSAGE");});boolean asyncFailed=false;try{task.get(5,TimeUnit.SECONDS);}catch(ExecutionException expected){asyncFailed=true;}check(asyncFailed,"Future still reports original failure");long deadline=System.currentTimeMillis()+3000;boolean recorded=false;while(System.currentTimeMillis()<deadline){String data=FailureLog.read(context).toString();check(!data.contains("PRIVATE_ASYNC_MESSAGE"),"Async message redacted");if(data.contains(component)&&data.contains("future_failed")){recorded=true;break;}Thread.sleep(20);}check(recorded,"Unobserved Future failure is logged");}finally{executor.shutdownNow();}
        }
        passed.add("Submitted and scheduled Future failures are logged without changing caller failure semantics");

        var prefs=context.getSharedPreferences("external_agent_grants",0);String prior=prefs.getString("grants",null);
        try{AgentGrantStore grants=new AgentGrantStore(context);String pkg=context.getPackageName();int uid=android.os.Process.myUid();check(grants.principal(uid,"reminders:read")==null,"Default deny");String client=grants.grant(pkg,Set.of("reminders:read"),System.currentTimeMillis()+60000);check(client.equals(grants.principal(uid,"reminders:read"))&&grants.principal(uid,"reminders:write")==null,"Only requested scope approved");grants.revoke(pkg);check(grants.principal(uid,"reminders:read")==null,"Revoked immediately");check(grants.grant(pkg,Set.of("reminders:read"),System.currentTimeMillis()+60000).equals(client),"Renewal preserves request namespace");JSONObject raw=new JSONObject(prefs.getString("grants","{}"));raw.getJSONObject(pkg).put("signer","different");prefs.edit().putString("grants",raw.toString()).commit();check(grants.principal(uid,"reminders:read")==null,"Changed certificate rejects old grant");}finally{if(prior==null)prefs.edit().remove("grants").commit();else prefs.edit().putString("grants",prior).commit();}
        passed.add("Real installed-app identity, certificate pinning, scope grants and revocation in isolated storage");

        String lifeName="verification_life_api_"+UUID.randomUUID();
        try{
            LifeStore store=new LifeStore(context,lifeName);ZonedDateTime now=ZonedDateTime.parse("2026-11-04T22:00:00+05:30[Asia/Kolkata]");
            store.change(UUID.randomUUID().toString(),state->{for(int i=0;i<5;i++)state.getJSONObject("facts").put("fact_"+i,new JSONObject().put("value","Reported interest "+i).put("source","User quote "+i));return "fixture";});
            JSONObject first=LifeDataTools.execute(store,UUID.randomUUID().toString(),"","read_profile",new JSONObject().put("cursor","").put("limit",2),now),second=LifeDataTools.execute(store,UUID.randomUUID().toString(),"","read_profile",new JSONObject().put("cursor",first.getString("next_cursor")).put("limit",2),now);
            check(first.getJSONObject("facts").length()==2&&second.getJSONObject("facts").length()==2&&!second.getJSONObject("facts").has("fact_0")&&second.getJSONObject("facts").getJSONObject("fact_2").getString("source").equals("User quote 2"),"Paged canonical profile retains attribution");
            String before=store.read().toString();boolean rejected=false;try{LifeDataTools.execute(store,UUID.randomUUID().toString(),"","read_profile",new JSONObject().put("cursor","").put("limit",41),now);}catch(IllegalArgumentException expected){rejected=true;}check(rejected&&before.equals(store.read().toString()),"Invalid read cannot mutate facts");
            passed.add("Headless profile pagination preserves sourced facts and validates read bounds");

            store.change(UUID.randomUUID().toString(),state->{state.getJSONArray("activities").put(new JSONObject().put("id","prior-activity").put("date",now.toLocalDate().toString()).put("minutes",35));state.getJSONArray("social").put(new JSONObject().put("id","prior-social").put("date",now.toLocalDate().toString()).put("feedback","Enjoyed it"));return "fixture";});
            String text="I rested and enjoyed some quiet time.",id=UUID.randomUUID().toString();JSONObject args=new JSONObject().put("date",now.toLocalDate().toString()).put("kind","night").put("text",text);LifeDataTools.execute(store,id,"Save this check-in: "+text,"save_checkin",args,now);LifeDataTools.execute(store,id,"Save this check-in: "+text,"save_checkin",args,now);
            JSONObject notes=LifeDataTools.execute(store,UUID.randomUUID().toString(),"","read_checkins",new JSONObject().put("days",7).put("cursor","").put("limit",1),now);
            check(notes.getJSONArray("checkins").length()==1&&notes.getJSONArray("checkins").getJSONObject(0).getString("note").equals(text)&&notes.getBoolean("missing_topics_are_unknown"),"One natural account, no duplicate retry or inferred categories");
            check(store.read().getJSONArray("activities").getJSONObject(0).getInt("minutes")==35&&store.read().getJSONArray("social").length()==1,"Unmentioned canonical logs preserved");
            boolean exact=false;try{LifeDataTools.execute(store,UUID.randomUUID().toString(),"Different words","save_checkin",args,now);}catch(IllegalArgumentException expected){exact=true;}check(exact,"No model-invented check-in text");
            passed.add("Headless check-in save/read is quote-bound, retry-safe and preserves prior category logs");
        }finally{context.deleteSharedPreferences(lifeName);}
        lifeName="verification_life_audit_"+UUID.randomUUID();
        try{LifeStore store=new LifeStore(context,lifeName);ZonedDateTime now=ZonedDateTime.parse("2026-11-04T22:00:00+05:30[Asia/Kolkata]");JSONObject args=new JSONObject().put("scope","week");JSONObject empty=LifeDataTools.execute(store,UUID.randomUUID().toString(),"","read_life_audit",args,now);check(empty.isNull("manual_activity_minutes")&&empty.isNull("weekly_target_minutes")&&empty.isNull("social_days_since_confirmed_activity_or_goal_start"),"Missing evidence is null, not zero");store.change(UUID.randomUUID().toString(),state->{state.getJSONArray("activities").put(new JSONObject().put("id","explicit-zero").put("date",now.toLocalDate().toString()).put("minutes",0));return "fixture";});JSONObject zero=LifeDataTools.execute(store,UUID.randomUUID().toString(),"","read_life_audit",args,now);check(zero.getInt("manual_activity_minutes")==0&&!zero.getBoolean("health_connect_included")&&zero.getBoolean("missing_records_are_not_inactivity"),"Explicitly reported zero remains distinct from unknown");}finally{context.deleteSharedPreferences(lifeName);}
        passed.add("Headless weekly audit distinguishes unknown, explicit zero and unconfigured targets");
        return passed;
    }
}
