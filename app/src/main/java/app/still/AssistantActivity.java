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
    private final ExecutorService accountWorker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable observer=this::render;
    private boolean foreground;
    private Dialog accountDialog;
    private boolean pendingVoice,autoSendSpeech,pendingSettings;
    private String activeHandoff,activeLife;
    private final BroadcastReceiver authReady=new BroadcastReceiver() {
        public void onReceive(Context context,Intent intent) {
            String url=intent.getStringExtra("url"); if(url==null||!url.startsWith("https://auth.openai.com/api/accounts/authorize?")) return;
            try { startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }
            catch(ActivityNotFoundException e) { toast("A browser is needed to connect ChatGPT."); stopService(new Intent(AssistantActivity.this,SignInService.class)); }
        }
    };
    private final Runnable authPoll=new Runnable() { public void run() {
        if(!foreground) return;
        var prefs=getSharedPreferences("agent_ui",MODE_PRIVATE); String result=prefs.getString("auth_result","");
        if(!result.isEmpty()) { prefs.edit().remove("auth_result").apply(); toast(result); render(); }
        main.postDelayed(this,1000);
    }};
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); coordinator=AgentCoordinator.get(this);
        if(state!=null) { draft=state.getString("draft",""); autoSendSpeech=state.getBoolean("auto_send_speech",false); activeHandoff=state.getString("active_handoff"); activeLife=state.getString("active_life"); }
        else { pendingVoice=CapturePreferences.VOICE.equals(getIntent().getAction()); pendingSettings=getIntent().getBooleanExtra("show_settings",false); }
    }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); pendingVoice=CapturePreferences.VOICE.equals(intent.getAction()); pendingSettings=intent.getBooleanExtra("show_settings",false); }
    @Override protected void onSaveInstanceState(Bundle state) { state.putString("draft",input==null?draft:input.getText().toString()); state.putBoolean("auto_send_speech",autoSendSpeech); state.putString("active_handoff",activeHandoff); state.putString("active_life",activeLife); super.onSaveInstanceState(state); }
    @Override protected void onPostResume() {
        super.onPostResume();
        if(getCallingActivity()!=null&&getCallingActivity().getClassName().equals("app.still.LifeActivity")&&getIntent().hasExtra("prepared_request")) { String request=getIntent().getStringExtra("prepared_request"); getIntent().removeExtra("prepared_request"); if(request!=null&&input!=null) { draft=request; input.setText(request); } }
        launchLife();
        if(pendingSettings) { pendingSettings=false; accountMenu(); }
        if(pendingVoice) { pendingVoice=false; if(coordinator.busy()) toast("Your agent is working. Tap Speak when it finishes."); else { autoSendSpeech=true; speak(); } }
    }
    @Override protected void onStart() { super.onStart(); registerReceiver(authReady,new IntentFilter(SignInService.READY),Context.RECEIVER_NOT_EXPORTED); coordinator.observe(observer); }
    @Override protected void onStop() { unregisterReceiver(authReady); coordinator.remove(observer); super.onStop(); }
    @Override protected void onResume() { super.onResume(); AlarmEngine.restore(this); foreground=true; render(); main.post(authPoll); }
    @Override protected void onPause() { foreground=false; main.removeCallbacks(authPoll); super.onPause(); }
    @Override protected void onDestroy() { accountWorker.shutdown(); super.onDestroy(); }
    private void render() {
        if(isFinishing()||isDestroyed()) return;
        if(input!=null) draft=input.getText().toString();
        int p=Ui.dp(this,22); LinearLayout shell=Ui.column(this); shell.setBackgroundColor(Ui.colors(this).background); setContentView(shell); Ui.bars(this);
        shell.setOnApplyWindowInsetsListener((v,i)->{ var bars=i.getInsets(WindowInsets.Type.systemBars()); shell.setPadding(0,bars.top,0,Math.max(bars.bottom,i.getInsets(WindowInsets.Type.ime()).bottom)); return i; });
        LinearLayout header=Ui.row(this); header.setPadding(Ui.dp(this,10),0,Ui.dp(this,12),0);
        View back=Ui.icon(this,"close",Ui.colors(this).ink,this::finish); back.setContentDescription("Back to tasks"); header.addView(back);
        header.addView(Ui.title(this,"Ask Simplify",24,Ui.colors(this).ink),new LinearLayout.LayoutParams(0,-2,1));
        View options=Ui.icon(this,"settings",Ui.colors(this).ink,this::accountMenu); options.setContentDescription("AI connection and preferences"); header.addView(options); shell.addView(header);
        ChatGptAccount account=ChatGptAccount.get(this); boolean connected=account.connected();
        TextView status=Ui.text(this,connected?"Using your ChatGPT plan":CompanionApps.available(this)?"Local reminders + Savour":"Offline reminders · connect for AI",12,Ui.colors(this).accentText); status.setPadding(p,Ui.dp(this,8),p,Ui.dp(this,8)); status.setOnClickListener(v->accountMenu()); status.setMinHeight(Ui.dp(this,48)); shell.addView(status);
        conversation=new ScrollView(this); conversation.setVerticalScrollBarEnabled(false); LinearLayout messages=Ui.column(this); messages.setPadding(p,Ui.dp(this,8),p,Ui.dp(this,16)); conversation.addView(messages); shell.addView(conversation,new LinearLayout.LayoutParams(-1,0,1));
        JSONArray history=coordinator.history();
        if(history.length()==0) {
            LinearLayout welcome=Ui.card(this,messages); welcome.addView(Ui.icon(this,"calm",Ui.colors(this).accentText,null)); welcome.addView(Ui.title(this,"Tell me once.\nI’ll take it from here.",28,Ui.colors(this).ink));
            welcome.addView(Ui.text(this,"Create, move, remove or restore reminders, mark them done, or save your usual reminder time.",15,Ui.colors(this).muted));
            welcome.addView(Ui.text(this,"Ask about a food craving or say “Open Savour” to use your separate food-memory app.",14,Ui.colors(this).muted));
            welcome.addView(Ui.text(this,"Try “Remind me to read tomorrow evening” or “Make my usual reminder time 8 am”.",14,Ui.colors(this).muted));
            if(!connected) welcome.addView(Ui.button(this,"Continue with ChatGPT",()->connect(false)));
        }
        for(int i=0;i<history.length();i++) try {
            JSONObject run=history.getJSONObject(i); TextView user=Ui.title(this,run.getString("input"),16,Ui.colors(this).ink); user.setPadding(Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16),Ui.dp(this,14)); user.setBackground(Ui.surface(this,Ui.colors(this).tint,20,false));
            LinearLayout.LayoutParams userLp=new LinearLayout.LayoutParams(-1,-2); userLp.setMargins(Ui.dp(this,24),Ui.dp(this,14),0,Ui.dp(this,6)); messages.addView(user,userLp);
            LinearLayout reply=Ui.card(this,messages); String state=run.getString("status");
            if(state.equals("thinking")) { LinearLayout progress=Ui.row(this); ProgressBar spinner=new ProgressBar(this); progress.addView(spinner,new LinearLayout.LayoutParams(Ui.dp(this,24),Ui.dp(this,24))); TextView working=Ui.text(this,"  Working on it…",15,Ui.colors(this).muted); working.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); progress.addView(working); reply.addView(progress); }
            else if(state.equals("handoff")||state.equals("opened")) {
                reply.addView(Ui.text(this,state.equals("handoff")?"Opening Savour with your food request…":"Your request was handed to Savour. Review and save food memories there.",15,Ui.colors(this).ink));
                reply.addView(Ui.secondary(this,"Open Savour",()->launchHandoff(run.optString("id"),run.optString("output"))));
            } else if(state.equals("life_ready")||state.equals("life_opened")) { reply.addView(Ui.text(this,"Your life review is open. Save any changes there.",15,Ui.colors(this).ink));
            } else {
                String result=run.getString("output").replaceAll(" \\[#\\d+\\]",""); TextView body=Ui.text(this,result,15,state.equals("failed")?Ui.colors(this).onWarning:Ui.colors(this).ink); body.setTextIsSelectable(true); reply.addView(body);
                if(state.equals("failed")) reply.addView(Ui.secondary(this,"Retry",()->{ if(!coordinator.busy()) try { coordinator.retry(run.getString("id"),run.getString("input")); } catch(Exception e) { toast(e.getMessage()); } }));
            }
        } catch(JSONException e) { toast("Could not display an assistant entry."); }
        LinearLayout compose=Ui.column(this); compose.setPadding(p,Ui.dp(this,8),p,Ui.dp(this,10));
        input=new EditText(this); input.setText(draft); input.setHint("What can I take off your mind?"); input.setContentDescription("Request for Simplify"); input.setTextSize(16); input.setTextColor(Ui.colors(this).ink); input.setHintTextColor(Ui.colors(this).muted); input.setMinLines(1); input.setMaxLines(4); input.setPadding(Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16),Ui.dp(this,14)); input.setBackground(Ui.surface(this,Ui.colors(this).card,20,true)); input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE); compose.addView(input);
        LinearLayout actions=Ui.row(this); Button voice=Ui.secondary(this,"Speak",this::speak); actions.addView(voice,new LinearLayout.LayoutParams(0,-2,1)); View gap=Ui.space(this,1); actions.addView(gap,new LinearLayout.LayoutParams(Ui.dp(this,10),1)); Button send=Ui.button(this,coordinator.busy()?"Working…":"Send",this::send); send.setEnabled(!coordinator.busy()); actions.addView(send,new LinearLayout.LayoutParams(0,-2,1)); compose.addView(actions); shell.addView(compose);
        shell.setFocusableInTouchMode(true); shell.requestFocus(); conversation.post(()->conversation.fullScroll(View.FOCUS_DOWN));
        if(foreground&&activeLife==null&&coordinator.pendingLife()!=null) main.post(this::launchLife);
        if(foreground&&activeHandoff==null&&coordinator.pendingHandoff()!=null) main.post(this::launchPendingHandoff);
    }
    private void launchLife() { if(!foreground||activeLife!=null) return; JSONObject pending=coordinator.pendingLife(); if(pending==null) return; try { JSONObject payload=new JSONObject(pending.getString("output")); activeLife=pending.getString("id"); coordinator.openedLife(activeLife); startActivityForResult(new Intent(this,LifeActivity.class).putExtra("mode",payload.getString("mode")).putExtra("query",payload.optString("query")).putExtra("request_id",activeLife),75); } catch(Exception e) { if(activeLife!=null) coordinator.failedHandoff(activeLife,"Could not open life review."); activeLife=null; } }
    private void launchPendingHandoff() { if(!foreground||activeHandoff!=null) return; JSONObject pending=coordinator.pendingHandoff(); if(pending!=null) launchHandoff(pending.optString("id"),pending.optString("output")); }
    private void launchHandoff(String id,String prompt) {
        if(!foreground) return;
        try { Intent intent=CompanionApps.request(this,id,prompt); activeHandoff=id; coordinator.openedHandoff(id); startActivityForResult(intent,73); }
        catch(Exception e) { activeHandoff=null; coordinator.failedHandoff(id,e.getMessage()==null?"Could not open Savour.":e.getMessage()); }
    }
    private void send() {
        if(coordinator.busy()) return; String text=input.getText().toString().trim(); if(text.isEmpty()) return;
        input.setText(""); draft=""; ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        try { coordinator.submit(text); } catch(Exception e) { draft=text; render(); toast(e.getMessage()); }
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
            String[] labels=profiles.stream().map(a->a[1]).toArray(String[]::new); new AlertDialog.Builder(this).setTitle("ChatGPT accounts").setItems(labels,(d,which)->{ try { account.select(profiles.get(which)[0]); render(); } catch(Exception e) { toast("Could not switch account."); } }).show();
        }));
        content.addView(Ui.secondary(this,"Add another account",()->connect(true)));
        content.addView(Ui.secondary(this,"Life & calendar",()->{ if(accountDialog!=null) accountDialog.dismiss(); startActivity(new Intent(this,LifeActivity.class)); }));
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
            main.post(()->{ if(isDestroyed()) return; String[] names=models.stream().map(m->m[1]).toArray(String[]::new); new AlertDialog.Builder(this).setTitle("Model for Simplify").setItems(names,(d,index)->{ try { account.selectModel(models.get(index)[0]); toast("Model updated."); } catch(Exception e) { toast("Could not save model."); } }).show(); });
        } catch(Exception e) { main.post(()->toast("Could not load models. Check your ChatGPT connection and usage.")); } });
    }
    private void speak() {
        try { startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true),42); }
        catch(ActivityNotFoundException e) { autoSendSpeech=false; toast("Speech input isn’t available. You can type instead."); }
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request==75) { String id=activeLife; activeLife=null; if(id!=null) { boolean valid=result==RESULT_OK&&data!=null&&data.getIntExtra("version",0)==1&&id.equals(data.getStringExtra("request_id")); coordinator.finishLife(id,valid&&"updated".equals(data.getStringExtra("outcome"))); } return; }
        if(request==73) {
            String id=activeHandoff; activeHandoff=null; if(id==null) return;
            try {
                if(result==RESULT_OK&&(data==null||data.getIntExtra("version",0)!=1||!id.equals(data.getStringExtra("request_id")))) { coordinator.failedHandoff(id,"Savour’s return could not be verified. Review your food memories in Savour."); return; }
                String outcome=result==RESULT_OK?data.getStringExtra("outcome"):"cancelled";
                if(!Set.of("saved","reviewed","opened_link","cancelled").contains(outcome==null?"":outcome)) outcome="cancelled";
                coordinator.finishHandoff(id,outcome);
            } catch(Exception e) { toast("Returned from Savour. Open its app to review the result."); }
            return;
        }
        if(request!=42) return;
        boolean submit=autoSendSpeech; autoSendSpeech=false;
        if(result!=RESULT_OK||data==null) return;
        var words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if(words!=null&&!words.isEmpty()) {
            draft=words.get(0); if(input!=null) input.setText(draft);
            if(submit&&!coordinator.busy()) { String text=draft.trim(); if(!text.isEmpty()) try { coordinator.submit(text); draft=""; if(input!=null) input.setText(""); } catch(Exception e) { toast(e.getMessage()); } }
            else if(submit) toast("Your request is ready. Tap Send when the agent finishes.");
        }
    }
    private void toast(String text) { if(!isDestroyed()) Toast.makeText(this,text,Toast.LENGTH_LONG).show(); }
}
