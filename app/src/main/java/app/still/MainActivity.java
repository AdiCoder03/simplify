package app.still;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.widget.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class MainActivity extends ThemedActivity {
    private EditText entry,homeInput; private String homeDraft=""; private boolean showingTasks; private final Handler homeHandler=new Handler(Looper.getMainLooper()); private final Runnable homeTick=new Runnable(){public void run(){ if(!showingTasks&&(homeInput==null||!homeInput.hasFocus())&&(composer==null||!composer.isShowing())&&(setupDialog==null||!setupDialog.isShowing())) render(); homeHandler.postDelayed(this,30000); }};
    private LinearLayout root; private View calmArtwork; private TextView calmTitle; private boolean keyboardVisible;
    private String draft="";
    private Dialog composer;
    private Dialog setupDialog;
    private String filter="Upcoming";
    private ScrollView taskScroll;
    private boolean firstRender=true;
    private boolean restoreComposer;
    private boolean pendingVoice;
    private android.content.SharedPreferences settings() { return getSharedPreferences("settings",MODE_PRIVATE); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); MessageBar.prepare(this,state); AlarmEngine.channels(this);
        if(state!=null) { homeDraft=state.getString("home_draft",""); showingTasks=state.getBoolean("showing_tasks",false); draft=state.getString("draft",""); filter=state.getString("filter","Upcoming"); restoreComposer=state.getBoolean("composer_open",false); }
        pendingVoice=state==null&&CapturePreferences.VOICE.equals(getIntent().getAction());
    }
    @Override protected void onDestroy(){MessageBar.destroy(this);super.onDestroy();}
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); pendingVoice=CapturePreferences.VOICE.equals(intent.getAction()); }
    @Override protected void onSaveInstanceState(Bundle state) { state.putString("home_draft",homeInput==null?homeDraft:homeInput.getText().toString()); state.putBoolean("showing_tasks",showingTasks); state.putString("draft",entry==null?draft:entry.getText().toString()); state.putString("filter",filter); state.putBoolean("composer_open",composer!=null&&composer.isShowing()); MessageBar.save(this,state); super.onSaveInstanceState(state); }
    @Override protected void onResume() { super.onResume(); AlarmEngine.restore(this); render(); homeHandler.removeCallbacks(homeTick); homeHandler.postDelayed(homeTick,30000); if(restoreComposer) { restoreComposer=false; compose(); } }
    @Override protected void onPostResume() { super.onPostResume(); if(pendingVoice) { pendingVoice=false; compose(); speak(); } }
    @Override protected void onPause() { homeHandler.removeCallbacks(homeTick); super.onPause(); }
    private void render() {
        if(homeInput!=null) homeDraft=homeInput.getText().toString();
        if(entry!=null&&composer!=null&&composer.isShowing()) draft=entry.getText().toString();
        int scrollY=taskScroll==null?0:taskScroll.getScrollY(),p=Ui.dp(this,24);
        LinearLayout shell=Ui.column(this); shell.setBackgroundColor(Ui.colors(this).background); setContentView(shell); Ui.bars(this);
        shell.setOnApplyWindowInsetsListener((v,i)->{ var bars=i.getInsets(WindowInsets.Type.systemBars()); shell.setPadding(0,bars.top,0,Math.max(bars.bottom,i.getInsets(WindowInsets.Type.ime()).bottom)); keyboardVisible=i.isVisible(WindowInsets.Type.ime()); resizeScene(); return i; });
        LinearLayout header=Ui.row(this); header.setPadding(p,Ui.dp(this,6),Ui.dp(this,12),0);
        TextView brand=Ui.title(this,"simplify.",29,Ui.colors(this).ink); header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        View photoButton=Ui.icon(this,"plus",Ui.colors(this).muted,()->startActivity(new Intent(this,PhotoActivity.class).putExtra("pick",true)));photoButton.setContentDescription("Add a photo or screenshot");header.addView(photoButton);
        View agentButton=Ui.icon(this,"calm",Ui.colors(this).accentText,()->startActivity(new Intent(this,AssistantActivity.class)));agentButton.setContentDescription("Talk with your agent");header.addView(agentButton);
        View settingsButton=Ui.icon(this,"settings",Ui.colors(this).ink,this::setup); settingsButton.setContentDescription("Simplify settings"); header.addView(settingsButton); shell.addView(header);
        taskScroll=new ScrollView(this); taskScroll.setFillViewport(true); taskScroll.setVerticalScrollBarEnabled(false); taskScroll.setClipToPadding(false);
        root=Ui.column(this); root.setPadding(p,Ui.dp(this,14),p,Ui.dp(this,16)); taskScroll.addView(root); shell.addView(taskScroll,new LinearLayout.LayoutParams(-1,0,1));
        calmArtwork=null; calmTitle=null; List<Task> tasks=new TaskStore(this).all(); tasks.removeIf(t->t.state.equals("deleted"));
        if(showingTasks) {
            root.addView(Ui.secondary(this,"‹  Back to now",()->{ showingTasks=false; render(); }));
        LinearLayout heading=Ui.row(this); TextView your=Ui.title(this,"Your space",21,Ui.colors(this).ink); heading.addView(your,new LinearLayout.LayoutParams(0,-2,1));
        long count=tasks.stream().filter(t->!t.state.equals("done")).count(); heading.addView(Ui.text(this,count+" open",13,Ui.colors(this).muted)); root.addView(heading); root.addView(Ui.space(this,8));
        LinearLayout tabs=Ui.row(this); tabs.setBackground(Ui.shape(Ui.colors(this).tint,Ui.dp(this,18))); tabs.setPadding(Ui.dp(this,4),Ui.dp(this,4),Ui.dp(this,4),Ui.dp(this,4));
        for(String name:new String[]{"Upcoming","Inbox","Done"}) {
            TextView tab=Ui.title(this,name,14,filter.equals(name)?Ui.colors(this).ink:Ui.colors(this).muted); tab.setGravity(Gravity.CENTER); tab.setMinHeight(Ui.dp(this,48));
            tab.setBackground(Ui.surface(this,filter.equals(name)?Ui.colors(this).card:Color.TRANSPARENT,14,false)); tab.setOnClickListener(v->{ filter=name; taskScroll.scrollTo(0,0); render(); });
            tab.setContentDescription(name+" tasks"); tab.setSelected(filter.equals(name)); tabs.addView(tab,new LinearLayout.LayoutParams(0,-2,1));
        } root.addView(tabs); root.addView(Ui.space(this,10));
        int shown=0; for(Task t:tasks) {
            boolean match=filter.equals("Done")?t.state.equals("done"):filter.equals("Inbox")?t.state.equals("inbox"):t.state.equals("scheduled")||t.state.equals("ringing");
            if(match) { taskCard(t); shown++; }
        }
        if(shown==0) {
            LinearLayout empty=Ui.card(this,root); empty.setGravity(Gravity.CENTER); empty.addView(Ui.icon(this,"calm",Ui.colors(this).accentText,null));
            empty.addView(Ui.title(this,filter.equals("Done")?"Small steps add up.":filter.equals("Inbox")?"A place for your thoughts.":"Room to breathe.",19,Ui.colors(this).ink));
            TextView description=Ui.text(this,filter.equals("Done")?"Finished tasks will live here.":filter.equals("Inbox")?"Save a thought now. Give it a time later.":"Nothing scheduled. Leave your next\nreminder here, and let it go.",14,Ui.colors(this).muted); description.setGravity(Gravity.CENTER); empty.addView(description);
        }
        } else {
            root.setGravity(Gravity.CENTER_VERTICAL); root.addView(Ui.text(this,"A LITTLE SPACE, JUST FOR YOU",11,Ui.colors(this).muted)); root.addView(Ui.space(this,18));
            Task due=HomeMoment.due(tasks,System.currentTimeMillis());
            if(due==null) calmScene(); else progress(due);
        }
        LinearLayout bottom=Ui.column(this); bottom.setPadding(p,Ui.dp(this,10),p,Ui.dp(this,10)); bottom.setBackgroundColor(Ui.colors(this).background);
        MessageBar bar=new MessageBar(this,homeDraft,"What’s on your mind?",app.still.agent.AgentCoordinator.get(this).busy(),this::sendHome,()->startActivity(new Intent(this,AssistantActivity.class).putExtra("audio_mode",true))); homeInput=bar.input; LinearLayout typingWelcome=Ui.row(this);typingWelcome.setContentDescription("Typing companion");typingWelcome.addView(new AgentFace(this,"round"),new LinearLayout.LayoutParams(Ui.dp(this,76),Ui.dp(this,80)));TextView welcome=Ui.text(this,"I’m here. Take your time.",14,Ui.colors(this).muted);typingWelcome.addView(welcome,new LinearLayout.LayoutParams(0,-2,1));bottom.addView(typingWelcome);bottom.addView(bar);Runnable showCompanion=()->typingWelcome.setVisibility(homeInput.hasFocus()||homeInput.length()>0?View.VISIBLE:View.GONE);homeInput.setOnFocusChangeListener((v,focused)->showCompanion.run());homeInput.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){showCompanion.run();}public void afterTextChanged(android.text.Editable e){}});showCompanion.run();
        bottom.addView(Ui.space(this,14)); LinearLayout shortcuts=Ui.row(this);
        shortcuts.addView(smallAction("Reminders",()->{ showingTasks=!showingTasks; render(); }),new LinearLayout.LayoutParams(0,Ui.dp(this,48),1));
        LinearLayout.LayoutParams shortcutGap=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1); shortcutGap.setMargins(Ui.dp(this,8),0,0,0); shortcuts.addView(smallAction("Life & calendar",()->startActivity(new Intent(this,LifeActivity.class))),shortcutGap); bottom.addView(shortcuts); shell.addView(bottom);
        root.setFocusableInTouchMode(true); root.requestFocus(); taskScroll.post(()->taskScroll.scrollTo(0,scrollY));
        if(firstRender) { Ui.appear(root); firstRender=false; }
    }
    private View smallAction(String label,Runnable action) { TextView v=Ui.title(this,label,13,Ui.colors(this).muted);v.setGravity(Gravity.CENTER);v.setBackground(Ui.surface(this,Ui.colors(this).tint,16,false));v.setFocusable(true);v.setContentDescription(label);v.setOnClickListener(w->action.run());return v; }
    private void resizeScene() { if(calmArtwork!=null) { var lp=calmArtwork.getLayoutParams(); int height=Ui.dp(this,keyboardVisible?96:260); if(lp.height!=height){lp.height=height;calmArtwork.setLayoutParams(lp);} } if(calmTitle!=null) calmTitle.setTextSize(keyboardVisible?22:29); }
    private void calmScene() { calmArtwork=new CalmScene(this,Themes.current(this)); root.addView(calmArtwork,new LinearLayout.LayoutParams(-1,Ui.dp(this,keyboardVisible?96:260))); TextView title=Ui.title(this,"A little room to breathe.",keyboardVisible?22:29,Ui.colors(this).ink);calmTitle=title;title.setGravity(Gravity.CENTER);root.addView(title);TextView detail=Ui.text(this,"Nothing needs you right now.",15,Ui.colors(this).muted);detail.setGravity(Gravity.CENTER);root.addView(detail); }
    private void progress(Task task) { root.addView(Ui.title(this,"How’s it going?",32,Ui.colors(this).ink));root.addView(Ui.space(this,12));LinearLayout card=Ui.card(this,root);card.addView(Ui.title(this,task.title,25,Ui.colors(this).ink));card.addView(Ui.text(this,"A moment to check in. Finish it, take a little longer, or leave it here.",15,Ui.colors(this).muted));card.addView(Ui.space(this,12));card.addView(Ui.button(this,"It’s done",()->checkComplete(task,card)));card.addView(Ui.secondary(this,"Give me "+app.still.agent.AndroidAgentRepository.snoozeMinutes(this)+" more minutes",()->{AlarmEngine.finish(this,task.id,true);AlarmEngine.refreshService(this);refresh();})); }
    private void sendHome() { if(homeInput==null)return;String text=homeInput.getText().toString().trim();if(text.isEmpty())return;try { boolean agent=CapturePreferences.useAgent(CapturePreferences.canUseAgent(this),CapturePreferences.manual(this));if(agent){var coordinator=app.still.agent.AgentCoordinator.get(this);if(coordinator.busy()){Toast.makeText(this,"Your agent is working. Your draft is kept here.",Toast.LENGTH_SHORT).show();return;}coordinator.submit(text);}else{var parsed=CommandParser.parse(text,ZonedDateTime.now());Task task=new TaskStore(this).add(parsed.title(),parsed.due(),parsed.daily());boolean armed=AlarmEngine.schedule(this,task);Toast.makeText(this,parsed.due()==0?"Saved to inbox":armed?"Reminder set":"Saved. Finish alarm setup in Settings.",Toast.LENGTH_LONG).show();}homeDraft="";homeInput.setText("");((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(homeInput.getWindowToken(),0);homeInput.clearFocus();if(agent)startActivity(new Intent(this,AssistantActivity.class));else render();}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("MainActivity","catch_1",e);message(e.getMessage()==null?"Could not send your request. Your draft is kept here.":e.getMessage());} }
    private void speakHome() { try { startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true),43); }catch(ActivityNotFoundException e){app.simplify.diagnostics.FailureLog.capture("MainActivity","catch_2",e);message("Speech input is unavailable. You can type instead.");} }
    private void taskCard(Task t) {
        LinearLayout card=Ui.card(this,root); card.setPadding(Ui.dp(this,6),Ui.dp(this,10),Ui.dp(this,4),Ui.dp(this,10)); LinearLayout row=Ui.row(this);
        View check=Ui.icon(this,t.state.equals("done")?"check":"circle",t.state.equals("done")?Ui.colors(this).accentText:Ui.colors(this).muted,t.state.equals("done")?null:()->{
            checkComplete(t,card);
        }); check.setContentDescription(t.state.equals("done")?"Completed":"Complete "+t.title); row.addView(check);
        LinearLayout body=Ui.column(this); TextView title=Ui.title(this,t.title,16,t.state.equals("done")?Ui.colors(this).muted:Ui.colors(this).ink); body.addView(title);
        String status=t.state.equals("done")?"Completed":t.state.equals("ringing")?"Ready for you now":t.due==0?"No time set":relative(t.due)+(t.daily?" · Daily":"");
        if(t.state.equals("scheduled")&&(!AlarmEngine.canSchedule(this)||!AlarmEngine.notifications(this))) status+="\nNot armed — finish setup";
        else if(t.state.equals("scheduled")&&t.due<System.currentTimeMillis()) status+="\nOverdue · awaiting alarm delivery";
        body.addView(Ui.text(this,status,12,t.state.equals("ringing")?Ui.colors(this).onWarning:Ui.colors(this).muted)); row.addView(body,new LinearLayout.LayoutParams(0,-2,1));
        View more=Ui.icon(this,"more",Ui.colors(this).muted,null); more.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES); more.setContentDescription("Options for "+t.title); more.setFocusable(true); more.setBackground(Ui.surface(this,Color.TRANSPARENT,24,false));
        more.setOnClickListener(v->{ PopupMenu menu=new PopupMenu(this,more); if(!t.state.equals("done")) { menu.getMenu().add("Set time").setOnMenuItemClickListener(i->{ pickTime(t); return true; }); if(t.state.equals("ringing")) menu.getMenu().add("Snooze "+app.still.agent.AndroidAgentRepository.snoozeMinutes(this)+" minutes").setOnMenuItemClickListener(i->{ AlarmEngine.finish(this,t.id,true); AlarmEngine.refreshService(this); refresh(); return true; }); }
            menu.getMenu().add("Delete").setOnMenuItemClickListener(i->{ new AlertDialog.Builder(this).setTitle("Delete this task?").setMessage(t.title).setNegativeButton("Keep",null).setPositiveButton("Delete",(d,w)->{ AlarmEngine.cancel(this,t.id); new TaskStore(this).delete(t.id); AlarmEngine.refreshService(this); refresh(); }).show(); return true; }); menu.show();
        }); row.addView(more); card.addView(row);
    }
    private void checkComplete(Task task,View card) {
        if(Boolean.TRUE.equals(card.getTag())) return; card.setTag(true);
        card.setEnabled(false);
        Runnable finish=()->{ AlarmEngine.finish(this,task.id,false); AlarmEngine.refreshService(this); refresh(); Toast.makeText(this,task.daily?"Done. Your next daily reminder is set.":"One less thing on your mind.",Toast.LENGTH_SHORT).show(); };
        if(android.animation.ValueAnimator.areAnimatorsEnabled()) card.animate().alpha(0).translationX(Ui.dp(this,16)).setDuration(150).withEndAction(finish).start(); else finish.run();
    }
    private void compose() {
        if(composer!=null&&composer.isShowing()) return;
        composer=new Dialog(this); LinearLayout sheet=Ui.column(this); int p=Ui.dp(this,24); sheet.setPadding(p,p,p,p); sheet.setBackground(Ui.shape(Ui.colors(this).background,Ui.dp(this,28)));
        LinearLayout heading=Ui.row(this); heading.addView(Ui.title(this,"Leave it with Simplify.",24,Ui.colors(this).ink),new LinearLayout.LayoutParams(0,-2,1));
        View close=Ui.icon(this,"close",Ui.colors(this).muted,()->composer.dismiss()); close.setContentDescription("Close reminder editor"); heading.addView(close); sheet.addView(heading);
        sheet.addView(Ui.text(this,"What would you like to remember?",14,Ui.colors(this).muted)); sheet.addView(Ui.space(this,14));
        entry=new EditText(this); entry.setText(draft); entry.setHint("e.g. Read tomorrow at 9 pm"); entry.setContentDescription("Reminder, including when to remind you"); entry.setTextSize(19); entry.setTextColor(Ui.colors(this).ink); entry.setHintTextColor(Ui.colors(this).muted); entry.setMinLines(2); entry.setMaxLines(4); entry.setGravity(Gravity.TOP); entry.setPadding(p,Ui.dp(this,18),p,Ui.dp(this,18)); entry.setBackground(Ui.surface(this,Ui.colors(this).card,20,true));
        entry.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE); sheet.addView(entry,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout tools=Ui.row(this); Button voice=Ui.secondary(this,"Speak",this::speak); Button time=Ui.secondary(this,"Choose time",()->pickTime(null)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1); lp.setMargins(0,Ui.dp(this,10),Ui.dp(this,8),0); tools.addView(voice,lp); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1); rp.setMargins(0,Ui.dp(this,10),0,0); tools.addView(time,rp); sheet.addView(tools);
        sheet.addView(Ui.space(this,10)); sheet.addView(Ui.button(this,"Save reminder",this::saveCommand));
        sheet.addView(Ui.text(this,"Try “in 20 minutes” or “every day at 8 pm”.\nNo time recognised? We’ll save it in your inbox.",12,Ui.colors(this).muted));
        ScrollView editorScroll=new ScrollView(this); editorScroll.setVerticalScrollBarEnabled(false); editorScroll.addView(sheet); composer.setContentView(editorScroll); Window window=composer.getWindow(); window.setBackgroundDrawableResource(android.R.color.transparent); window.setLayout(-1,-2); window.setGravity(Gravity.BOTTOM); window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        sheet.setOnApplyWindowInsetsListener((v,i)->{ int bottom=Math.max(i.getInsets(WindowInsets.Type.systemBars()).bottom,i.getInsets(WindowInsets.Type.ime()).bottom); sheet.setPadding(p,p,p,p+bottom); return i; });
        composer.setOnDismissListener(d->{ draft=entry.getText().toString(); ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(entry.getWindowToken(),0); });
        composer.show(); window.setLayout(-1,-2); Ui.appear(sheet); entry.requestFocus();
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }
    private void closeComposer() { if(entry!=null) entry.setText(""); draft=""; if(composer!=null) composer.dismiss(); }
    private String relative(long epoch) {
        var due=Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()); var today=LocalDate.now();
        String day=due.toLocalDate().equals(today)?"Today":due.toLocalDate().equals(today.plusDays(1))?"Tomorrow":DateTimeFormatter.ofPattern("EEE, d MMM",Locale.getDefault()).format(due);
        return day+" · "+DateTimeFormatter.ofPattern("h:mm a",Locale.getDefault()).format(due);
    }
    private void saveCommand() {
        try {
            CommandParser.Result parsed=CommandParser.parse(entry.getText().toString(),ZonedDateTime.now());
            Task t=new TaskStore(this).add(parsed.title(),parsed.due(),parsed.daily()); boolean armed=AlarmEngine.schedule(this,t);
            closeComposer(); filter=parsed.due()==0?"Inbox":"Upcoming"; refresh();
            if(parsed.due()>0&&!armed) message("Task saved, but the alarm is NOT armed. Finish setup.");
            else Toast.makeText(this,parsed.due()==0?"Saved to inbox · no alarm set":"Reminder set · "+relative(parsed.due()),Toast.LENGTH_LONG).show();
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("MainActivity","catch_3",e); message(e.getMessage()==null?"Could not save task":e.getMessage()); }
    }
    private void pickTime(Task existing) {
        String title=existing==null?entry.getText().toString().trim():existing.title;
        if(title.isEmpty()) { message("Enter the task first."); return; }
        Calendar calendar=Calendar.getInstance(); if(existing!=null&&existing.due>0) calendar.setTimeInMillis(existing.due);
        new DatePickerDialog(this,(view,year,month,day)->{
            new TimePickerDialog(this,(time,hour,minute)->{
                ZonedDateTime due=LocalDate.of(year,month+1,day).atTime(hour,minute).atZone(ZoneId.systemDefault());
                if(!due.isAfter(ZonedDateTime.now())) { message("Choose a future time."); return; }
                Task t=existing==null?new TaskStore(this).add(title,due.toInstant().toEpochMilli(),false):existing;
                if(existing!=null) { AlarmEngine.cancel(this,t.id); t.due=due.toInstant().toEpochMilli(); t.state="scheduled"; t.dailyHour=hour; t.dailyMinute=minute; new TaskStore(this).put(t); }
                boolean armed=AlarmEngine.schedule(this,t);
                if(existing==null) closeComposer(); filter="Upcoming"; refresh();
                if(armed) Toast.makeText(this,"Reminder set · "+relative(t.due),Toast.LENGTH_LONG).show(); else message("Saved without an active alarm. Finish setup.");
            },calendar.get(Calendar.HOUR_OF_DAY),calendar.get(Calendar.MINUTE),android.text.format.DateFormat.is24HourFormat(this)).show();
        },calendar.get(Calendar.YEAR),calendar.get(Calendar.MONTH),calendar.get(Calendar.DAY_OF_MONTH)).show();
    }
    private void speak() {
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT,"What do you need to remember?").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
        try { startActivityForResult(i,41); } catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("MainActivity","catch_4",e); message("Speech input is unavailable. You can type instead."); }
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data); if(MessageBar.result(this,request,result,data))return;
        if(request==43&&result==RESULT_OK&&data!=null) { var words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS); if(words!=null&&!words.isEmpty()) { homeDraft=words.get(0); if(homeInput!=null) homeInput.setText(homeDraft); } return; }
        if(request==41&&result==RESULT_OK&&data!=null) {
            ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(words!=null&&!words.isEmpty()) { draft=words.get(0); if(entry!=null) entry.setText(draft); }
        }
    }
    private void setup() {
        LinearLayout content=Ui.column(this); int p=Ui.dp(this,16); content.setPadding(p,p,p,p);
        ScrollView scroll=new ScrollView(this); scroll.addView(content);
        boolean exact=AlarmEngine.canSchedule(this),notify=AlarmEngine.notifications(this);
        NotificationManager nm=getSystemService(NotificationManager.class);
        content.addView(Ui.title(this,"A little setup. More peace of mind.",23,Ui.colors(this).ink));
        content.addView(Ui.title(this,"Make Simplify yours",19,Ui.colors(this).ink));
        content.addView(Ui.text(this,CompanionApps.available(this)?"Connected companion · Savour\nAsk Simplify about food cravings or your saved dishes.":"Food companion · install Savour to connect your food memories.",13,Ui.colors(this).muted));
        content.addView(Ui.secondary(this,"Updates, ideas & reviews",()->startActivity(new Intent(this,UpdatesActivity.class))));
        content.addView(Ui.secondary(this,"Fitness & calories",()->startActivity(new Intent(this,HubActivity.class).putExtra("module","fitness"))));
        content.addView(Ui.secondary(this,"Learning & sources",()->startActivity(new Intent(this,HubActivity.class).putExtra("module","learning"))));
        content.addView(Ui.secondary(this,"Food memories & deals",()->startActivity(new Intent(this,HubActivity.class).putExtra("module","food"))));
        content.addView(Ui.secondary(this,"Agent connections",()->{if(setupDialog!=null)setupDialog.dismiss();startActivity(new Intent(this,ConnectionsActivity.class));}));
        content.addView(Ui.secondary(this,"Diagnostics",()->{if(setupDialog!=null)setupDialog.dismiss();startActivity(new Intent(this,DiagnosticsActivity.class));}));
        content.addView(Ui.secondary(this,"Agent profile & documents",()->{if(setupDialog!=null)setupDialog.dismiss();startActivity(new Intent(this,CoachActivity.class));}));
        content.addView(Ui.secondary(this,"Life & calendar",()->{ if(setupDialog!=null) setupDialog.dismiss(); startActivity(new Intent(this,LifeActivity.class)); }));
        content.addView(Ui.secondary(this,"Appearance · "+Themes.current(this).name,()->{ if(setupDialog!=null) setupDialog.dismiss(); startActivity(new Intent(this,ThemeActivity.class)); }));
        Switch manual=new Switch(this); manual.setText("Use manual reminder capture"); manual.setMinHeight(Ui.dp(this,48)); manual.setChecked(CapturePreferences.manual(this));
        manual.setThumbTintList(android.content.res.ColorStateList.valueOf(Ui.colors(this).accent));
        manual.setOnCheckedChangeListener((button,on)->{ CapturePreferences.manual(this,on); render(); }); content.addView(manual);
        content.addView(Ui.text(this,"The home message bar sends to your connected agent. Without an agent it saves a manual reminder. Turn this on to always use manual capture. The widget still talks to your agent when connected.",13,Ui.colors(this).muted));
        content.addView(Ui.secondary(this,"AI connection & model",()->CapturePreferences.settings(this)));
        content.addView(Ui.secondary(this,"Add voice widget to home screen",()->VoiceWidget.pin(this)));
        content.addView(Ui.text(this,"The widget starts speech after a tap and sends the finished request to your agent. Cancel speech to send nothing. Without an agent, speech fills the manual reminder editor for review.",13,Ui.colors(this).muted));
        content.addView(Ui.space(this,16));
        content.addView(Ui.text(this,"Exact alarms: "+(exact?"allowed":"needs permission")+"\nNotifications: "+(notify?"allowed":"needs permission")+"\nFull-screen alarms: "+(Build.VERSION.SDK_INT<34||nm.canUseFullScreenIntent()?"allowed":"needs permission"),14,Ui.colors(this).muted));
        content.addView(Ui.text(this,"Allow these once, then test with your phone locked. Recheck after system updates or changing notification settings.",15,Ui.colors(this).muted));
        content.addView(Ui.secondary(this,"1 · Allow notifications",()->{
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
            else open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        }));
        content.addView(Ui.secondary(this,"2 · Allow alarms & reminders",()->open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())))));
        if(Build.VERSION.SDK_INT>=34) content.addView(Ui.secondary(this,"3 · Allow full-screen alarms",()->open(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+getPackageName())))));
        content.addView(Ui.secondary(this,"4 · Allow alarms in Do Not Disturb",()->open(new Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS))));
        content.addView(Ui.secondary(this,"5 · Check Samsung battery settings",()->open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())))));
        content.addView(Ui.text(this,"On your S24: App info → Battery → Unrestricted, if available. Also check Settings → Battery → Background usage limits, and keep Simplify out of Sleeping / Deep sleeping apps.",14,Ui.colors(this).muted));
        int volume=settings().getInt("volume",70);
        TextView label=Ui.text(this,"Reminder alarm volume · "+volume+"%",16,Ui.colors(this).ink); content.addView(label);
        SeekBar seek=new SeekBar(this); seek.setMin(10); seek.setMax(100); seek.setProgress(volume); content.addView(seek);
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.colors(this).accent)); seek.setThumbTintList(android.content.res.ColorStateList.valueOf(Ui.colors(this).accent));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar,int progress,boolean user) { if(user) { settings().edit().putInt("volume",progress).apply(); label.setText("Reminder alarm volume · "+progress+"%"); } }
            public void onStartTrackingTouch(SeekBar bar) {} public void onStopTrackingTouch(SeekBar bar) {}
        });
        content.addView(Ui.text(this,"When a reminder rings, Simplify sets the phone’s alarm volume to this level. Ringer volume is unchanged. Alarms still follow your Do Not Disturb rules.",13,Ui.colors(this).muted));
        Switch vibration=new Switch(this); vibration.setText("Vibrate while ringing"); vibration.setChecked(settings().getBoolean("vibrate",true));
        vibration.setOnCheckedChangeListener((b,on)->settings().edit().putBoolean("vibrate",on).apply()); content.addView(vibration);
        content.addView(Ui.button(this,"Test alarm in 30 seconds",()->{
            if(!AlarmEngine.canSchedule(this)||!AlarmEngine.notifications(this)) { message("Enable exact alarms and notifications first."); return; }
            Task t=new TaskStore(this).add("A little reminder to test your setup",System.currentTimeMillis()+30_000,false);
            boolean armed=AlarmEngine.schedule(this,t); refresh(); Toast.makeText(this,armed?"Test set for 30 seconds. Lock your phone.":"Test saved, but not armed. Check permissions.",Toast.LENGTH_LONG).show();
        }));
        content.addView(Ui.text(this,"Validation: try the 30-second alarm while locked, on silent, with DND allowing alarms, offline, and after restarting. Until these pass on your phone, keep an existing alarm as backup. Voice input uses your installed speech provider and may use its online service.",14,Ui.colors(this).muted));
        content.addView(Ui.text(this,"Simplify works offline. Force-stopping the app, turning off the phone or revoking permissions can prevent reminders. Reopen Simplify after a force-stop.",13,Ui.colors(this).muted));
        setupDialog=new AlertDialog.Builder(this).setTitle("Simplify settings").setView(scroll).setPositiveButton("Done",(d,w)->{ AlarmEngine.restore(this); refresh(); }).show();
    }
    private void open(Intent intent) { try { startActivity(intent); } catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("MainActivity","catch_5",e); message("Open this setting manually in Android Settings."); } }
    private void refresh() { if(entry!=null) entry.clearFocus(); render(); }
    private void message(String text) { new AlertDialog.Builder(this).setMessage(text).setPositiveButton("OK",null).show(); }
    private String format(long epoch) { return DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a",Locale.getDefault()).format(Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault())); }
}
