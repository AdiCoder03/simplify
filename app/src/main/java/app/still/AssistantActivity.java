package app.still;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.widget.*;
import app.still.agent.*;
import app.still.auth.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

/** Presentation only: requests go through the coordinator, never directly into task storage. */
public final class AssistantActivity extends ThemedActivity {
    private AgentCoordinator coordinator;
    private EditText input; private String draft=""; private ScrollView conversation;
    private final ExecutorService accountWorker=app.simplify.diagnostics.DiagnosticExecutors.single("AssistantActivity");
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable observer=this::render;
    private boolean foreground,audioMode,showHistory,awaitingAudioReply; private String voiceRequestId="",spokenRun="",voiceStatus="Tap to talk. I’ll send your words when you finish."; private CoachAudio audio; private TextView voiceLabel;private Button talkButton;private TextView stopReply;private View menuAnchor;
    private Dialog accountDialog;
    private boolean pendingVoice,autoSendSpeech,pendingSettings,pendingAudioStart;
    private String activeHandoff,activeLife;
    private final BroadcastReceiver authReady=new BroadcastReceiver() {
        public void onReceive(Context context,Intent intent) {
            String url=intent.getStringExtra("url"); if(url==null||!url.startsWith("https://auth.openai.com/api/accounts/authorize?")) return;
            try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
            catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_1",e); toast("A browser is needed to connect ChatGPT."); stopService(new Intent(AssistantActivity.this,SignInService.class)); }
        }
    };
    private final Runnable authPoll=new Runnable() { public void run() {
        if(!foreground) return;
        var prefs=getSharedPreferences("agent_ui",MODE_PRIVATE); String result=prefs.getString("auth_result","");
        if(!result.isEmpty()) { prefs.edit().remove("auth_result").apply(); toast(result); render(); }
        main.postDelayed(this,1000);
    }};
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); MessageBar.prepare(this,state); audio=new CoachAudio(this,new CoachAudio.Listener(){public void status(String text){voiceStatus=text;if(voiceLabel!=null)voiceLabel.setText(text);if(talkButton!=null&&audio!=null)talkButton.setText(audio.listening()?"Cancel listening":"Tap to talk");if(stopReply!=null&&audio!=null)stopReply.setVisibility(audio.speaking()?View.VISIBLE:View.GONE);}public void heard(String text){if(!foreground)return;try{awaitingAudioReply=true;voiceRequestId=coordinator.submit(text);render();}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_2",e);draft=text;voiceStatus="Your words are kept as a draft. Switch to typing when you’re ready.";if(voiceLabel!=null)voiceLabel.setText(voiceStatus);toast(e.getMessage());}}}); coordinator=AgentCoordinator.get(this);
        if(state!=null) { draft=state.getString("draft",""); autoSendSpeech=state.getBoolean("auto_send_speech",false); activeHandoff=state.getString("active_handoff"); activeLife=state.getString("active_life");audioMode=state.getBoolean("audio_mode",false);showHistory=state.getBoolean("show_history",false);spokenRun=state.getString("spoken_run","");awaitingAudioReply=state.getBoolean("awaiting_audio_reply",false);voiceRequestId=state.getString("voice_request_id",""); }
        else { audioMode=getIntent().getBooleanExtra("audio_mode",false); pendingAudioStart=audioMode; pendingVoice=CapturePreferences.VOICE.equals(getIntent().getAction()); pendingSettings=getIntent().getBooleanExtra("show_settings",false); }
    }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); pendingVoice=CapturePreferences.VOICE.equals(intent.getAction()); pendingSettings=intent.getBooleanExtra("show_settings",false); if(intent.getBooleanExtra("audio_mode",false)){pendingAudioStart=true;voiceRequestId="";audioMode=true;showHistory=false;} }
    @Override protected void onSaveInstanceState(Bundle state) { state.putString("draft",input==null?draft:input.getText().toString()); state.putBoolean("auto_send_speech",autoSendSpeech); state.putString("active_handoff",activeHandoff); state.putString("active_life",activeLife);state.putBoolean("audio_mode",audioMode);state.putBoolean("show_history",showHistory);state.putString("voice_request_id",voiceRequestId);state.putString("spoken_run",spokenRun);state.putBoolean("awaiting_audio_reply",awaitingAudioReply); MessageBar.save(this,state); super.onSaveInstanceState(state); }
    @Override protected void onPostResume() {
        super.onPostResume();
        if(getCallingActivity()!=null&&getCallingActivity().getPackageName().equals(getPackageName())&&Set.of("app.still.LifeActivity","app.still.CoachActivity").contains(getCallingActivity().getClassName())&&getIntent().hasExtra("prepared_request")) { String request=getIntent().getStringExtra("prepared_request"); getIntent().removeExtra("prepared_request"); if(request!=null&&input!=null) { draft=request; input.setText(request); } }
        if(pendingAudioStart){pendingAudioStart=false;beginAudio();}
        launchLife();
        if(pendingSettings) { pendingSettings=false; accountMenu(); }
        if(pendingVoice) { pendingVoice=false; if(coordinator.busy()) toast("Your agent is working. Tap Speak when it finishes."); else { audioMode=true;showHistory=false;render();autoSendSpeech=true; speakExternal(); } }
    }
    @Override protected void onStart() { super.onStart(); registerReceiver(authReady,new IntentFilter(SignInService.READY),Context.RECEIVER_NOT_EXPORTED); coordinator.observe(observer); }
    @Override protected void onStop() { unregisterReceiver(authReady); coordinator.remove(observer); super.onStop(); }
    @Override protected void onResume() { super.onResume(); AlarmEngine.restore(this); foreground=true; render(); main.post(authPoll); }
    @Override protected void onPause() { foreground=false; if(audio!=null)audio.pause(); main.removeCallbacks(authPoll); super.onPause(); }
    @Override protected void onDestroy() { MessageBar.destroy(this); accountWorker.shutdown();if(audio!=null)audio.close(); super.onDestroy(); }
    private void render() {
        if(isFinishing()||isDestroyed()) return;
        if(input!=null) draft=input.getText().toString();
        int p=Ui.dp(this,22); LinearLayout shell=Ui.column(this); shell.setBackgroundColor(Ui.colors(this).background); setContentView(shell); Ui.bars(this);
        shell.setOnApplyWindowInsetsListener((v,i)->{ var bars=i.getInsets(WindowInsets.Type.systemBars()); shell.setPadding(0,bars.top,0,Math.max(bars.bottom,i.getInsets(WindowInsets.Type.ime()).bottom)); return i; });
        LinearLayout header=Ui.row(this); header.setPadding(Ui.dp(this,10),0,Ui.dp(this,12),0);
        View back=Ui.icon(this,"close",Ui.colors(this).ink,this::finish); back.setContentDescription("Back to tasks"); header.addView(back);
        org.json.JSONObject persona=new app.still.coach.CoachStore(this).read().optJSONObject("profile");audio.configure(persona);
        header.addView(Ui.title(this,persona.optString("name","Simplify"),24,Ui.colors(this).ink),new LinearLayout.LayoutParams(0,-2,1));
        View options=Ui.icon(this,"more",Ui.colors(this).ink,this::agentMenu); options.setContentDescription("Agent menu"); menuAnchor=options;header.addView(options); shell.addView(header);
        ChatGptAccount account=ChatGptAccount.get(this); boolean connected=account.connected();
        TextView status=Ui.text(this,getSharedPreferences("model_route",0).getString("route",connected?"Online connection saved":CompanionApps.available(this)?"Local tools + companions":"Local tools · connect for AI"),12,Ui.colors(this).accentText); status.setPadding(p,Ui.dp(this,8),p,Ui.dp(this,8)); status.setOnClickListener(v->accountMenu()); status.setMinHeight(Ui.dp(this,48)); shell.addView(status);
        conversation=new ScrollView(this); conversation.setVerticalScrollBarEnabled(false); LinearLayout messages=Ui.column(this); messages.setPadding(p,Ui.dp(this,8),p,Ui.dp(this,16)); conversation.addView(messages); shell.addView(conversation,new LinearLayout.LayoutParams(-1,0,1));
        JSONArray history=coordinator.history();
        AgentFace face=new AgentFace(this,persona.optString("face","round")); messages.addView(face,new LinearLayout.LayoutParams(-1,Ui.dp(this,audioMode?190:132)));
        TextView greeting=Ui.title(this,persona.optString("greeting","I’m here. We can take this one step at a time."),23,Ui.colors(this).ink);greeting.setGravity(Gravity.CENTER);messages.addView(greeting);messages.addView(Ui.space(this,12));
        if(!showHistory){voiceLabel=Ui.text(this,audioMode?voiceStatus:"What would you like a little help with?",14,Ui.colors(this).muted);voiceLabel.setGravity(Gravity.CENTER);voiceLabel.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);messages.addView(voiceLabel);}
        if(!connected&&history.length()==0)messages.addView(Ui.secondary(this,"Connect my AI",()->connect(false)));
        if(audioMode){textAudioControls(messages);if(history.length()>0&&history.optJSONObject(history.length()-1).optString("id").equals(voiceRequestId)){JSONObject latest=history.optJSONObject(history.length()-1);String state=latest.optString("status");if(state.equals("done")||state.equals("failed")){String reply=latest.optString("output");TextView response=Ui.text(this,reply,16,Ui.colors(this).ink);response.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);response.setTextIsSelectable(true);messages.addView(response);maybeSpeak(latest,persona);}else if(state.equals("thinking")){voiceLabel.setText("Taking a moment to help…");}}}
        if(!audioMode) for(int i=showHistory?0:Math.max(0,history.length()-1);i<history.length();i++) try {
            JSONObject run=history.getJSONObject(i);if(showHistory&&run.optBoolean("ephemeral",false))continue; TextView user=Ui.title(this,run.getString("input"),16,Ui.colors(this).ink); user.setPadding(Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16),Ui.dp(this,14)); user.setBackground(Ui.surface(this,Ui.colors(this).tint,20,false));
            LinearLayout.LayoutParams userLp=new LinearLayout.LayoutParams(-1,-2); userLp.setMargins(Ui.dp(this,24),Ui.dp(this,14),0,Ui.dp(this,6)); messages.addView(user,userLp);
            LinearLayout reply=Ui.card(this,messages); String state=run.getString("status");
            if(state.equals("thinking")) { LinearLayout progress=Ui.row(this); ProgressBar spinner=new ProgressBar(this); progress.addView(spinner,new LinearLayout.LayoutParams(Ui.dp(this,24),Ui.dp(this,24))); TextView working=Ui.text(this,"  Working on it…",15,Ui.colors(this).muted); working.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); progress.addView(working); reply.addView(progress); }
            else if(state.equals("handoff")||state.equals("opened")) {
                reply.addView(Ui.text(this,state.equals("handoff")?"Opening Savour with your food request…":"Your request was handed to Savour. Review and save food memories there.",15,Ui.colors(this).ink));
                reply.addView(Ui.secondary(this,"Open Savour",()->launchHandoff(run.optString("id"),run.optString("output"))));
            } else if(state.equals("life_ready")||state.equals("life_opened")) { reply.addView(Ui.text(this,"Your life review is open. Save any changes there.",15,Ui.colors(this).ink));
            } else {
                String result=run.getString("output").replaceAll(" \\[#\\d+\\]",""); TextView body=Ui.text(this,result,15,state.equals("failed")?Ui.colors(this).onWarning:Ui.colors(this).ink); body.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);body.setTextIsSelectable(true); reply.addView(body);
                if(state.equals("failed")) reply.addView(Ui.secondary(this,"Retry",()->{ if(!coordinator.busy()) try { coordinator.retry(run.getString("id"),run.getString("input")); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_3",e); toast(e.getMessage()); } }));
            }
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_4",e); toast("Could not display an assistant entry."); }
        boolean typing=input!=null&&input.hasFocus();
        if(!audioMode){
        LinearLayout compose=Ui.column(this); compose.setPadding(p,Ui.dp(this,16),p,Ui.dp(this,12));
        MessageBar bar=new MessageBar(this,draft,"What’s on your mind?",coordinator.busy(),this::send,this::speak); input=bar.input; compose.addView(bar); shell.addView(compose);
        shell.setFocusableInTouchMode(true); if(typing) input.requestFocus(); else shell.requestFocus(); if(showHistory)conversation.post(()->conversation.fullScroll(View.FOCUS_DOWN));
        } else {input=null;shell.setFocusableInTouchMode(true);shell.requestFocus();}
        if(foreground)main.post(()->{if(!isDestroyed()&&foreground&&coordinator.claimSearchLocationPermission())requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},92);});
        if(foreground&&activeLife==null&&coordinator.pendingLife()!=null) main.post(this::launchLife);
        if(foreground&&activeHandoff==null&&coordinator.pendingHandoff()!=null) main.post(this::launchPendingHandoff);
    }
    private void textAudioControls(LinearLayout messages){messages.addView(Ui.space(this,20));talkButton=Ui.button(this,audio.listening()?"Cancel listening":"Tap to talk",()->{if(audio.listening()){audio.cancelListening();render();}else beginAudio();});messages.addView(talkButton);stopReply=Ui.text(this,"Stop reply",14,Ui.colors(this).accentText);stopReply.setGravity(Gravity.CENTER);stopReply.setMinHeight(Ui.dp(this,48));stopReply.setVisibility(audio.speaking()?View.VISIBLE:View.GONE);stopReply.setOnClickListener(v->{audio.stopSpeaking();stopReply.setVisibility(View.GONE);voiceStatus="Take your time. I’m here.";if(voiceLabel!=null)voiceLabel.setText(voiceStatus);});messages.addView(stopReply);messages.addView(Ui.text(this,"Your words send when recognition finishes. Tap again to cancel. Speech uses the phone’s provider; it may use an online service.",12,Ui.colors(this).muted));}
    private void beginAudio(){if(coordinator.busy()){toast("I’m finishing your last request. One moment.");return;}if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},91);return;}audio.listen();render();}
    private void maybeSpeak(JSONObject run,JSONObject profile){if(!awaitingAudioReply||!foreground||!profile.optBoolean("spoken_replies",true)||run.optString("id").equals(spokenRun))return;awaitingAudioReply=false;spokenRun=run.optString("id");audio.say(run.optString("output"));}
    private void agentMenu(){View anchor=menuAnchor==null?getWindow().getDecorView():menuAnchor;PopupMenu menu=new PopupMenu(this,anchor);for(String title:List.of(audioMode?"Type a message":"Audio mode","Photo / screenshot context","Updates & reviews","Food memories","Food deal comparison","Fitness & calories","Learning & sources","Local AI & fallback","Documents & goals","Agent profile","Mood check-in","Check-in settings","Monthly approach","Saved action history","AI connection"))menu.getMenu().add(title).setOnMenuItemClickListener(item->{switch(title){case "Type a message":audioMode=false;showHistory=false;audio.pause();render();break;case "Audio mode":speak();break;case "Saved action history":audioMode=false;showHistory=true;audio.pause();render();break;case "AI connection":accountMenu();break;case "Photo / screenshot context":startActivity(new Intent(this,PhotoActivity.class).putExtra("pick",true));break;case "Updates & reviews":startActivity(new Intent(this,UpdatesActivity.class));break;case "Food memories":startActivity(new Intent(this,HubActivity.class).putExtra("module","food"));break;case "Food deal comparison":startActivity(new Intent(this,DealActivity.class));break;case "Fitness & calories":startActivity(new Intent(this,HubActivity.class).putExtra("module","fitness"));break;case "Learning & sources":startActivity(new Intent(this,HubActivity.class).putExtra("module","learning"));break;case "Local AI & fallback":startActivity(new Intent(this,LocalAiActivity.class));break;default:String section=switch(title){case "Agent profile"->"profile";case "Mood check-in"->"mood";case "Check-in settings"->"settings";case "Monthly approach"->"review";default->"home";};startActivity(new Intent(this,CoachActivity.class).putExtra("section",section));}return true;});menu.show();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==92){coordinator.searchLocationPermissionResult(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED);return;}if(request==91){if(foreground&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==android.content.pm.PackageManager.PERMISSION_GRANTED)beginAudio();else{voiceStatus="Microphone permission was not granted. You can switch to typing.";render();}}}
    private void launchLife() { if(!foreground||activeLife!=null) return; JSONObject pending=coordinator.pendingLife(); if(pending==null) return; try { JSONObject payload=new JSONObject(pending.getString("output")); activeLife=pending.getString("id"); coordinator.openedLife(activeLife); String mode=payload.getString("mode");Intent screen=Set.of("food","fitness","learning").contains(mode)?new Intent(this,HubActivity.class).putExtra("module",mode):mode.equals("updates")?new Intent(this,UpdatesActivity.class):mode.equals("deals")?new Intent(this,DealActivity.class):mode.equals("photos")?new Intent(this,PhotoActivity.class).putExtra("pick",true):mode.equals("local_ai")?new Intent(this,LocalAiActivity.class):Set.of("documents","mood").contains(mode)?new Intent(this,CoachActivity.class).putExtra("section",mode.equals("mood")?"mood":"home"):new Intent(this,LifeActivity.class).putExtra("mode",mode);startActivityForResult(screen.putExtra("query",payload.optString("query")).putExtra("request_id",activeLife),75); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_5",e); if(activeLife!=null) coordinator.failedHandoff(activeLife,"Could not open life review."); activeLife=null; } }
    private void launchPendingHandoff() { if(!foreground||activeHandoff!=null) return; JSONObject pending=coordinator.pendingHandoff(); if(pending!=null) launchHandoff(pending.optString("id"),pending.optString("output")); }
    private void launchHandoff(String id,String prompt) {
        if(!foreground) return;
        try { Intent intent=CompanionApps.request(this,id,prompt); activeHandoff=id; coordinator.openedHandoff(id); startActivityForResult(intent,73); }
        catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_6",e); activeHandoff=null; coordinator.failedHandoff(id,e.getMessage()==null?"Could not open Savour.":e.getMessage()); }
    }
    private void send() {
        if(coordinator.busy()) return; String text=input.getText().toString().trim(); if(text.isEmpty()) return;
        input.setText(""); draft=""; ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        try { coordinator.submit(text); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_7",e); draft=text; render(); toast(e.getMessage()); }
    }
    private void connect(boolean newAccount) {
        if(coordinator.busy()) { toast("Wait for the current request to finish."); return; }
        toast("Opening secure ChatGPT sign-in…");
        if(accountDialog!=null) accountDialog.dismiss();
        startForegroundService(new Intent(this,SignInService.class).putExtra("new_account",newAccount));
    }
    private void accountMenu() {
        if(coordinator.busy()) { toast("Wait for the current request to finish."); return; }
        ChatGptAccount account=ChatGptAccount.get(this); LinearLayout content=Ui.column(this); int p=Ui.dp(this,18); content.setPadding(p,p,p,p); ScrollView scroll=new ScrollView(this); scroll.addView(content);
        content.addView(Ui.title(this,account.label(),20,Ui.colors(this).ink));
        content.addView(Ui.text(this,"Simplify runs on your phone. AI requests run online through your eligible ChatGPT plan; no API key or separate backend is needed.",14,Ui.colors(this).muted));
        content.addView(Ui.text(this,"When you ask, your request, current tasks, saved defaults and recent assistant turns are sent to OpenAI. Your saved alarms run locally, even offline.",13,Ui.colors(this).muted));
        if(!account.connected()) content.addView(Ui.button(this,"Continue with ChatGPT",()->connect(false)));
        else {
            content.addView(Ui.text(this,"Model: "+(account.selectedModel().isEmpty()?"Choose automatically from your account":account.selectedModel()),13,Ui.colors(this).muted));
            content.addView(Ui.secondary(this,"Choose model",this::chooseModel));
            content.addView(Ui.secondary(this,"Reconnect account",()->connect(false)));
            content.addView(Ui.secondary(this,"Sign out",()->{
                toast("Signing out…"); accountWorker.submit(()->{ boolean revoked=account.signOut(); main.post(()->{ if(!isDestroyed()) { render(); toast(revoked?"Signed out. Local reminders are unchanged.":"Signed out locally. Remote revocation wasn’t confirmed; disconnect Simplify in ChatGPT settings."); } }); });
            }));
        }
        content.addView(Ui.secondary(this,"Switch saved account",()->{
            List<String[]> profiles=account.listProfiles(); if(profiles.isEmpty()) { toast("No saved accounts yet."); return; }
            String[] labels=profiles.stream().map(a->a[1]).toArray(String[]::new); new AlertDialog.Builder(this).setTitle("ChatGPT accounts").setItems(labels,(d,which)->{ try { account.select(profiles.get(which)[0]); render(); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_8",e); toast("Could not switch account."); } }).show();
        }));
        content.addView(Ui.secondary(this,"Add another account",()->connect(true)));
        content.addView(Ui.secondary(this,"Life & calendar",()->{ if(accountDialog!=null) accountDialog.dismiss(); startActivity(new Intent(this,LifeActivity.class)); }));
        content.addView(Ui.secondary(this,"Agent connections",()->startActivity(new Intent(this,ConnectionsActivity.class))));
        content.addView(Ui.secondary(this,"Diagnostics",()->startActivity(new Intent(this,DiagnosticsActivity.class))));
        content.addView(Ui.secondary(this,"Local AI routing & fallback",()->startActivity(new Intent(this,LocalAiActivity.class))));
        content.addView(Ui.secondary(this,"Test online connection",()->{if(accountDialog!=null)accountDialog.dismiss();startActivity(new Intent(this,ConnectionActivity.class));}));
        content.addView(Ui.secondary(this,"Manage ChatGPT usage",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://chatgpt.com/settings/usage")))));
        var defaults=new AndroidAgentRepository(this).load().defaults;
        content.addView(Ui.text(this,"Your defaults\nReminder time: "+defaults.get("reminder_time")+"\nSnooze: "+defaults.get("snooze_minutes")+" minutes\nYou can change these by asking Simplify.",14,Ui.colors(this).muted));
        content.addView(Ui.secondary(this,"Cancel pending sign-in",()->stopService(new Intent(this,SignInService.class))));
        accountDialog=new AlertDialog.Builder(this).setTitle("AI connection").setView(scroll).setPositiveButton("Done",null).show();
    }
    private void chooseModel() {
        toast("Loading models for your account…");
        accountWorker.submit(()->{ try {
            ChatGptAccount account=ChatGptAccount.get(this); List<String[]> models=new ChatGptProvider(account,HttpsTransport.system()).models();
            main.post(()->{ if(isDestroyed()) return; String[] names=models.stream().map(m->m[1]).toArray(String[]::new); new AlertDialog.Builder(this).setTitle("Model for Simplify").setItems(names,(d,index)->{ try { account.selectModel(models.get(index)[0]); toast("Model updated."); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_9",e); toast("Could not save model."); } }).show(); });
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_10",e); main.post(()->toast("Could not load models. Check your ChatGPT connection and usage.")); } });
    }
    private void speak(){voiceRequestId="";audioMode=true;showHistory=false;render();beginAudio();}
    private void speakExternal() {
        try { startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true),42); }
        catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_11",e); autoSendSpeech=false; toast("Speech input isn’t available. You can type instead."); }
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data); if(MessageBar.result(this,request,result,data))return;
        if(request==75) { String id=activeLife; activeLife=null; if(id!=null) { boolean valid=result==RESULT_OK&&data!=null&&data.getIntExtra("version",0)==1&&id.equals(data.getStringExtra("request_id")); coordinator.finishLife(id,valid&&"updated".equals(data.getStringExtra("outcome"))); } return; }
        if(request==73) {
            String id=activeHandoff; activeHandoff=null; if(id==null) return;
            try {
                if(result==RESULT_OK&&(data==null||data.getIntExtra("version",0)!=1||!id.equals(data.getStringExtra("request_id")))) { coordinator.failedHandoff(id,"Savour’s return could not be verified. Review your food memories in Savour."); return; }
                String outcome=result==RESULT_OK?data.getStringExtra("outcome"):"cancelled";
                if(!Set.of("saved","reviewed","opened_link","cancelled").contains(outcome==null?"":outcome)) outcome="cancelled";
                coordinator.finishHandoff(id,outcome);
            } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_12",e); toast("Returned from Savour. Open its app to review the result."); }
            return;
        }
        if(request!=42) return;
        boolean submit=autoSendSpeech; autoSendSpeech=false;
        if(result!=RESULT_OK||data==null) return;
        var words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if(words!=null&&!words.isEmpty()) {
            draft=words.get(0); if(input!=null) input.setText(draft);
            if(submit&&!coordinator.busy()) { awaitingAudioReply=true;String text=draft.trim(); if(!text.isEmpty()) try { voiceRequestId=coordinator.submit(text); draft=""; if(input!=null) input.setText(""); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("AssistantActivity","catch_13",e); toast(e.getMessage()); } }
            else if(submit) toast("Your request is ready. Tap Send when the agent finishes.");
        }
    }
    private void toast(String text) { if(!isDestroyed()) Toast.makeText(this,text,Toast.LENGTH_LONG).show(); }
}
