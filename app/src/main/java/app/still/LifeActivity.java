package app.still;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.provider.CalendarContract;
import android.speech.RecognizerIntent;
import android.view.*;
import android.widget.*;
import app.still.life.*;
import org.json.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Calendar, check-ins, sourced personal memory and social review, separate from reminder capture. */
public final class LifeActivity extends ThemedActivity {
    private String mode="home",requestId="",outcome="viewed",eventQuery=""; private LinearLayout root;
    private Bundle restoredDraft; private final Map<String,EditText> fields=new LinkedHashMap<>();
    private LifeStore store; private final ExecutorService worker=app.simplify.diagnostics.DiagnosticExecutors.single("LifeActivity"); private final Handler main=new Handler(Looper.getMainLooper());
    private EditText voiceTarget,cityInput; private Dialog activeDialog; private TextView searchStatus; private LinearLayout eventResults; private LocalDate searchDate=LocalDate.now();
    @Override public void onCreate(Bundle state) { super.onCreate(state); store=new LifeStore(this); mode=getIntent().getStringExtra("mode"); if(mode==null) mode="home"; if(Intent.ACTION_VIEW_PERMISSION_USAGE.equals(getIntent().getAction())) mode="privacy"; requestId=getIntent().getStringExtra("request_id"); if(requestId==null) requestId=""; eventQuery=getIntent().getStringExtra("query"); if(eventQuery==null) eventQuery=""; if(state!=null) { restoredDraft=state.getBundle("fields"); mode=state.getString("mode",mode); searchDate=LocalDate.parse(state.getString("search_date",searchDate.toString())); } }
    @Override protected void onResume() { super.onResume(); if(root==null) render(); }
    @Override protected void onSaveInstanceState(Bundle state) { Bundle values=new Bundle(); for(var entry:fields.entrySet()) values.putString(entry.getKey(),entry.getValue().getText().toString()); state.putBundle("fields",values); state.putString("mode",mode); state.putString("search_date",searchDate.toString()); super.onSaveInstanceState(state); }
    @Override protected void onDestroy() { if(activeDialog!=null) activeDialog.dismiss(); worker.shutdown(); main.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override public void finish() { if(!requestId.isEmpty()) setResult(RESULT_OK,new Intent().putExtra("version",1).putExtra("request_id",requestId).putExtra("outcome",outcome)); super.finish(); }
    private void show(String next) { mode=next; render(); }
    private void render() {
        if(isDestroyed()) return; fields.clear(); root=Ui.screen(this); LinearLayout header=Ui.row(this); View close=Ui.icon(this,"close",Ui.colors(this).ink,this::finish); close.setContentDescription("Back to Simplify"); header.addView(close); header.addView(Ui.title(this,"A little space for life",24,Ui.colors(this).ink)); root.addView(header);
        if(mode.equals("privacy")) { text(root,"Health Connect is optional. Simplify reads only steps and exercise-session duration in the foreground to support your manual weekly review. It does not request routes, medical records, history or background health access. Raw health data is not sent to your AI provider. Check-in notes may update your editable About me document through AI only when profile learning is enabled. Calendar context sharing is separately configurable."); button(root,"Health Connect settings",()->open(HealthBridge.settings(this)),false); return; }
        if(mode.equals("morning")){morning();return;}
        if(mode.equals("night")){night();return;}
        HorizontalScrollView tabs=new HorizontalScrollView(this); tabs.setHorizontalScrollBarEnabled(false); LinearLayout row=Ui.row(this);
        for(String tab:List.of("home","morning","night","weekly","calendar","social","profile","settings")) { Button button=Ui.secondary(this,tab.equals("profile")?"About me":tab.substring(0,1).toUpperCase()+tab.substring(1),()->show(tab)); row.addView(button,new LinearLayout.LayoutParams(-2,-2)); } tabs.addView(row); root.addView(tabs);
        switch(mode) { case "morning": morning(); break; case "night": night(); break; case "weekly": weekly(); break; case "calendar": calendar(); break; case "social": social(); break; case "events": events(); break; case "profile": profile(); break; case "settings": settings(); break; default: home(); }
    }
    private void home() {
        title(root,"Know what matters.\nMake room for it."); text(root,"Your calendar, daily check-ins, activity and social goals live here. Attendance and activity are based on your account—not guessed from a calendar booking.");
        button(root,"Morning check-in",()->show("morning"),true); button(root,"Night check-in",()->show("night"),false); button(root,"Weekly activity & social review",()->show("weekly"),false); button(root,"Calendar & recurring dates",()->show("calendar"),false); button(root,"Find something social",()->show("events"),false); button(root,"Your running About me document",()->show("profile"),false);
    }
    private void morning(){
        LocalDate date=LocalDate.now();String id="morning:"+date;String saved="";JSONArray entries=store.read().optJSONArray("checkins");for(int i=0;i<entries.length();i++)if(entries.optJSONObject(i).optString("id").equals(id))saved=entries.optJSONObject(i).optString("note");
        title(root,"A gentle start.");text(root,"What would make today feel worthwhile? A few words are enough.");root.addView(Ui.space(this,12));
        LinearLayout card=Ui.card(this,root);EditText note=field(card,"Your plans",getSharedPreferences("checkin_drafts",0).getString(id,saved),true);note.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6000)});note.setMinLines(5);note.setGravity(Gravity.TOP|Gravity.START);note.setHint("A priority, a thought, something you want to make room for…");
        LinearLayout tools=Ui.row(this);View mic=Ui.icon(this,"mic",Ui.colors(this).muted,()->speak(note));mic.setContentDescription("Speak your morning check-in");tools.addView(mic);TextView hint=Ui.text(this,"Your words are saved here first.",12,Ui.colors(this).muted);tools.addView(hint,new LinearLayout.LayoutParams(0,-2,1));card.addView(tools);
        TextView status=Ui.text(this,"",13,Ui.colors(this).accentText);root.addView(status);Handler drafts=new Handler(Looper.getMainLooper());final Runnable[] pending={null};note.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence v,int start,int count,int after){}public void onTextChanged(CharSequence v,int start,int before,int count){if(pending[0]!=null)drafts.removeCallbacks(pending[0]);pending[0]=()->getSharedPreferences("checkin_drafts",0).edit().putString(id,note.getText().toString()).apply();drafts.postDelayed(pending[0],500);}public void afterTextChanged(android.text.Editable e){}});
        app.still.life.MorningCheckIn saver=new app.still.life.MorningCheckIn(
            (request,day,value)->store.change(request,state->{app.still.life.MorningCheckIn.put(state,day,value);return "Morning check-in saved";}),
            (group,value)->new app.still.updates.UpdateStore(this).capture(group,value));
        java.util.function.BooleanSupplier save=()->{
            try{
                String value=note.getText().toString().trim();
                var savedResult=saver.save(UUID.randomUUID().toString(),date,value);
                // A draft cache failure must not undo or misreport an already committed journal entry.
                getSharedPreferences("checkin_drafts",0).edit().putString(id,value).apply();
                outcome="updated";
                status.setText(savedResult.indexed?"Saved on your phone. Your check-in stays safe if a model is unavailable.":"Saved on your phone. Organizing this note into updates is pending.");
                return true;
            }catch(Exception e){app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_1",e);toast(e.getMessage());return false;}
        };
        root.addView(Ui.space(this,12));Button saveButton=Ui.button(this,"Save check-in",()->save.getAsBoolean());root.addView(saveButton);
        TextView plan=Ui.text(this,"Plan with my agent  →",14,Ui.colors(this).accentText);plan.setMinHeight(Ui.dp(this,48));plan.setGravity(Gravity.CENTER);
        plan.setOnClickListener(v->{if(!save.getAsBoolean())return;String value=note.getText().toString().trim();if(!value.isBlank())startActivityForResult(new Intent(this,AssistantActivity.class).putExtra("prepared_request","Help me plan my day from this saved check-in. Create reminders only where I explicitly ask: "+value),77);});root.addView(plan);
        TextView glance=Ui.text(this,"Today at a glance  ▾",14,Ui.colors(this).muted);glance.setMinHeight(Ui.dp(this,48));glance.setGravity(Gravity.CENTER_VERTICAL);root.addView(glance);glance.setOnClickListener(v->{glance.setEnabled(false);dayContext(date);});
    }
    private void night() {
        LocalDate date=LocalDate.now();String id="night:"+date,saved="";JSONArray entries=store.read().optJSONArray("checkins");
        for(int i=0;i<entries.length();i++)if(entries.optJSONObject(i).optString("id").equals(id))saved=entries.optJSONObject(i).optString("note");
        title(root,"How did today feel?");
        text(root,"You can tell me about movement or exercise, people you spent time with, how you felt, and anything you noticed about yourself. Mention anything you want me to remember or change.");
        root.addView(Ui.space(this,12));LinearLayout card=Ui.card(this,root);
        EditText note=field(card,"Your day",getSharedPreferences("checkin_drafts",0).getString(id,saved),true);note.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6000)});note.setMinLines(5);note.setGravity(Gravity.TOP|Gravity.START);note.setHint("Tell me about your day…");
        LinearLayout tools=Ui.row(this);View mic=Ui.icon(this,"mic",Ui.colors(this).muted,()->speak(note));mic.setContentDescription("Speak your night check-in");tools.addView(mic);card.addView(tools);
        TextView status=Ui.text(this,"",13,Ui.colors(this).accentText);root.addView(status);
        root.addView(Ui.space(this,12));root.addView(Ui.button(this,"Save check-in",()->{
            try{
                String value=note.getText().toString().trim();String result=new NightCheckIn(store).save(UUID.randomUUID().toString(),date,value);
                getSharedPreferences("checkin_drafts",0).edit().putString(id,value).apply();outcome="updated";status.setText(result);
                try{new app.still.updates.UpdateStore(this).capture(id,value);}catch(RuntimeException ignored){app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_2",ignored);/* Canonical note is already saved. */}
                if(store.config().optBoolean("profile_learning",true)&&!value.isBlank())worker.submit(()->{
                    try{ProfileLearner.learn(this,value);}catch(Exception ignored){app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_3",ignored);/* No network failure may undo the saved account. */}
                });
            }catch(Exception e){app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_4",e);toast(e.getMessage());}
        }));
    }
    private void dayContext(LocalDate date) {
        title(root,"Calendar and reminders"); TextView calendar=Ui.text(this,"Loading your calendar…",14,Ui.colors(this).muted); root.addView(calendar); DeviceCalendar provider=new DeviceCalendar(this);
        worker.submit(()->{ StringBuilder text=new StringBuilder(); try { if(provider.allowed()) { JSONArray events=provider.upcoming(date.atStartOfDay(ZoneId.systemDefault()).toInstant(),date.plusDays(2).atStartOfDay(ZoneId.systemDefault()).toInstant()); for(int i=0;i<events.length();i++) { JSONObject event=events.getJSONObject(i); text.append("• ").append(event.optString("title")).append(" · ").append(Instant.parse(event.getString("start_at")).atZone(ZoneId.systemDefault()).toLocalDateTime()).append('\n'); } if(events.length()==0) text.append("No events in this calendar window.\n"); } else text.append("Calendar not connected yet.\n"); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_5",e); text.append("Calendar could not be read right now.\n"); }
            String result=text.toString(); main.post(()->{ if(!isDestroyed()) calendar.setText(result); });
        });
        for(Task task:new TaskStore(this).all()) if(!Set.of("done","deleted","inbox").contains(task.state)&&Instant.ofEpochMilli(task.due).atZone(ZoneId.systemDefault()).toLocalDate().equals(date)) text(root,"• "+task.title+" · "+Instant.ofEpochMilli(task.due).atZone(ZoneId.systemDefault()).toLocalTime());
    }
    private void weekly() {
        title(root,"Your week, without guesswork."); LifeAudit audit=new LifeAudit(store.read(),ZonedDateTime.now()); text(root,audit.summary()); button(root,"Adjust my activity goal and schedules",()->show("settings"),false);
        TextView health=Ui.text(this,"Optional Health Connect data will appear here when connected.",14,Ui.colors(this).muted); root.addView(health);
        button(root,"Read Health Connect summary",()->HealthBridge.readWeek(this,value->{ if(!isDestroyed()) health.setText(value); }),false); button(root,"Connect steps & exercise data",this::healthPermission,false);
        if(audit.socialDue) text(root,"Your social goal needs attention: no social activity has been logged for "+audit.daysSinceSocial+" days. This is based on your logs, not a claim about where you went.");
        button(root,"Review social time & event ideas",()->show("social"),true);
        title(root,"Your recent check-ins"); JSONArray notes=store.read().optJSONArray("checkins"); for(int i=notes.length()-1;i>=Math.max(0,notes.length()-14);i--) { JSONObject note=notes.optJSONObject(i); if(!note.optString("note").isBlank()) text(root,note.optString("date")+" · "+note.optString("kind")+"\n"+note.optString("note")); }
    }
    private void healthPermission() { if(Build.VERSION.SDK_INT<34) { toast("This build’s Health Connect integration needs Android 14 or later. Manual logs still work."); return; } requestPermissions(new String[]{HealthBridge.STEPS,HealthBridge.EXERCISE},82); }
    private void calendar() {
        title(root,"A date you don’t have to hold."); DeviceCalendar calendar=new DeviceCalendar(this);
        text(root,"Connect the calendars available on your phone. Upcoming event titles, dates and locations can be included in your AI requests; control this in Life settings. Calendar events do not count as attended social activities until you confirm them.");
        if(!calendar.allowed()) { button(root,"Allow calendar access",()->requestPermissions(new String[]{Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR},81),true); return; }
        button(root,"Choose calendar",()->worker.submit(()->{ try { List<String[]> list=calendar.calendars(); String[] names=list.stream().map(a->a[1]).toArray(String[]::new); main.post(()->{ if(!isDestroyed()) new AlertDialog.Builder(this).setTitle("Calendar for new events").setItems(names,(d,index)->{ calendar.select(Long.parseLong(list.get(index)[0])); toast("Calendar selected."); }).show(); }); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_6",e); main.post(()->toast(e.getMessage())); } }),false);
        button(root,"Add an event",()->eventEditor(false),true); button(root,"Save a birthday / yearly date",()->eventEditor(true),false); dayContext(LocalDate.now());
    }
    private void eventEditor(boolean birthday) {
        final String eventId=UUID.randomUUID().toString(); LinearLayout body=dialogBody(); EditText title=field(body,"Event title",birthday?"Birthday":"",false); final LocalDate[] date={LocalDate.now()}; final LocalTime[] time={LocalTime.of(9,0)};
        final Button[] day={null}; day[0]=Ui.secondary(this,date[0].toString(),()->new DatePickerDialog(this,(v,y,m,d)->{ date[0]=LocalDate.of(y,m+1,d); day[0].setText(date[0].toString()); },date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth()).show()); body.addView(day[0]);
        button(body,"Choose start time",()->new TimePickerDialog(this,(v,h,m)->time[0]=LocalTime.of(h,m),time[0].getHour(),time[0].getMinute(),false).show(),false);
        Switch allDay=new Switch(this); allDay.setText("All-day date"); allDay.setChecked(birthday); body.addView(allDay);
        EditText duration=field(body,"Duration minutes", "60",false); duration.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        Spinner repeat=new Spinner(this); repeat.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"none","daily","weekly","monthly","yearly"})); repeat.setSelection(birthday?4:0); body.addView(repeat);
        EditText location=field(body,"Location (optional)","",false),description=field(body,"Notes (optional)","",true);
        button(body,"Add to calendar",()->{
            try { ZonedDateTime start=date[0].atTime(allDay.isChecked()?LocalTime.MIDNIGHT:time[0]).atZone(ZoneId.systemDefault()),end=allDay.isChecked()?start.plusDays(1):start.plusMinutes(Integer.parseInt(duration.getText().toString()));
                JSONObject data=new JSONObject().put("title",title.getText().toString()).put("start_at",start.toOffsetDateTime().toString()).put("end_at",end.toOffsetDateTime().toString()).put("timezone",ZoneId.systemDefault().getId()).put("all_day",allDay.isChecked()).put("recurrence",repeat.getSelectedItem().toString()).put("location",location.getText().toString()).put("description",description.getText().toString()); CalendarEventSpec spec=new CalendarEventSpec(data); String id=eventId;
                worker.submit(()->{ String result; boolean success; try { result=new DeviceCalendar(this).create(id,spec); success=true; } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_7",e); result=e.getMessage(); success=false; } String message=result; boolean saved=success; main.post(()->{ if(!isDestroyed()) { toast(message); if(saved) { if(activeDialog!=null) activeDialog.dismiss(); outcome="updated"; render(); } } }); });
            } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_8",e); toast("Check the event’s dates, duration and title."); }
        },true); showDialog(body,"Calendar event");
    }
    private void social() {
        title(root,"More of the right company."); LifeAudit audit=new LifeAudit(store.read(),ZonedDateTime.now()); text(root,audit.daysSinceSocial<0?"Record a social activity or start a goal; attendance is never inferred from bookings.":"Last logged social activity / goal start was "+audit.daysSinceSocial+" days ago.");
        button(root,"I want to socialise more",()->{ store.change(UUID.randomUUID().toString(),state->{ state.getJSONObject("config").put("social_goal",true); if(!state.getJSONObject("config").has("social_goal_started")) state.getJSONObject("config").put("social_goal_started",LocalDate.now().toString()); return "Social goal started."; }); RoutineReceiver.restore(this); toast("Social goal on. The gap threshold is editable in settings."); },true);
        button(root,"Record social activity & feedback",this::socialEditor,false); button(root,"Look up events for where I’ll be",()->show("events"),false);
        JSONArray social=store.read().optJSONArray("social"); for(int i=social.length()-1;i>=Math.max(0,social.length()-10);i--) { JSONObject event=social.optJSONObject(i); text(root,event.optString("date")+" · "+event.optString("label")+"\n"+event.optString("feedback")); }
    }
    private void socialEditor() {
        LinearLayout body=dialogBody(); EditText label=field(body,"What did you attend?","",false),date=field(body,"Date (YYYY-MM-DD)",LocalDate.now().toString(),false),rating=field(body,"Enjoyment 0–5 (0 = not rated)","0",false),feedback=field(body,"What suited you? What didn’t?","",true); rating.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        button(body,"Save social activity",()->{ try { JSONObject args=new JSONObject().put("date",date.getText().toString()).put("label",label.getText().toString()).put("rating",Integer.parseInt(rating.getText().toString())).put("feedback",feedback.getText().toString()); String result=LifeActions.execute(this,UUID.randomUUID().toString(),"",new app.still.agent.AgentPlan.Action("log_social",args),ZonedDateTime.now()); toast(result); activeDialog.dismiss(); outcome="updated"; render(); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_9",e); toast(e.getMessage()); } },true); showDialog(body,"Social memory");
    }
    private void profile() {
        title(root,"About me, as I change."); text(root,"Facts come from your own account, with source notes and optional validity dates. Update or remove anything that no longer fits.");
        JSONObject facts=store.read().optJSONObject("facts"); Iterator<String> keys=facts.keys(); while(keys.hasNext()) { String key=keys.next(); JSONObject fact=facts.optJSONObject(key); LinearLayout card=Ui.card(this,root); title(card,key.replace('_',' ')); text(card,fact.optString("value")); text(card,"Source: "+fact.optString("source")+"\n"+fact.optString("valid_from")+" → "+fact.optString("valid_until")); button(card,"Edit",()->factEditor(key,fact),false); button(card,"Remove this fact",()->{ store.change(UUID.randomUUID().toString(),state->{ state.getJSONObject("facts").remove(key); return "Fact removed."; }); outcome="updated"; render(); },false); }
        button(root,"Add a fact, interest or travel plan",()->factEditor("",null),true); button(root,"Export current About me document",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/markdown").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Simplify-about-me.md"),83),false); store.document();
    }
    private void factEditor(String existing,JSONObject fact) {
        LinearLayout body=dialogBody(); EditText key=field(body,"Fact key (e.g. current_city)",existing,false); key.setEnabled(existing.isEmpty()); EditText value=field(body,"Fact or preference",fact==null?"":fact.optString("value"),true);
        String[] kinds={"fact","current_city","planned_city","interest","preference"}; Spinner kind=new Spinner(this); kind.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,kinds)); if(fact!=null) kind.setSelection(Math.max(0,Arrays.asList(kinds).indexOf(fact.optString("kind")))); body.addView(kind);
        EditText from=field(body,"Valid from YYYY-MM-DD (optional)",fact==null?"":fact.optString("valid_from"),false),until=field(body,"Valid until YYYY-MM-DD (optional)",fact==null?"":fact.optString("valid_until"),false);
        button(body,"Save to About me",()->{ try { String quote=value.getText().toString().trim(); store.change(UUID.randomUUID().toString(),state->{ LifeStore.profile(state,"upsert",key.getText().toString().trim(),quote,kind.getSelectedItem().toString(),from.getText().toString().trim(),until.getText().toString().trim(),quote,quote); return "Profile updated."; }); activeDialog.dismiss(); outcome="updated"; render(); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_10",e); toast(e.getMessage()); } },true); showDialog(body,"Personal fact");
    }
    private void events() {
        title(root,"Find your next good evening."); text(root,"Search the city relevant to your plans. A matching dated travel fact takes precedence over your saved current city; approximate device location is optional and only checked when you ask.");
        cityInput=field(root,"City for this search",LifeStore.city(store.read(),searchDate),false); final Button[] dateButton={null}; dateButton[0]=Ui.secondary(this,"Search from "+searchDate,()->new DatePickerDialog(this,(v,y,m,d)->{ searchDate=LocalDate.of(y,m+1,d); dateButton[0].setText("Search from "+searchDate); String planned=LifeStore.city(store.read(),searchDate); if(!planned.isBlank()) cityInput.setText(planned); },searchDate.getYear(),searchDate.getMonthValue()-1,searchDate.getDayOfMonth()).show()); root.addView(dateButton[0]);
        EditText query=field(root,"What would you enjoy?",eventQuery,true); button(root,"Use my approximate current city",this::currentCity,false);
        searchStatus=Ui.text(this,"",14,Ui.colors(this).muted); root.addView(searchStatus); eventResults=Ui.column(this); root.addView(eventResults);
        button(root,"Find events with my AI",()->{ String city=cityInput.getText().toString().trim(); eventQuery=query.getText().toString(); if(city.isEmpty()) { toast("Choose a city, add a travel fact, or use approximate location."); return; } searchStatus.setText("Looking up official event sources…"); worker.submit(()->{ try { JSONArray events=EventDiscovery.search(this,city,searchDate,eventQuery); main.post(()->{ if(isDestroyed()) return; eventResults.removeAllViews(); searchStatus.setText(events.length()==0?"No source-backed listings could be verified. Browse the official sites below.":"Suggestions from live sources. Check current dates, availability and prices on the event page."); for(int i=0;i<events.length();i++) { JSONObject event=events.optJSONObject(i); LinearLayout card=Ui.card(this,eventResults); title(card,event.optString("title")); text(card,event.optString("date")+" · "+event.optString("place")+"\n"+event.optString("reason")); button(card,"Open official event page",()->open(new Intent(Intent.ACTION_VIEW,Uri.parse(event.optString("url")))),false); } }); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_11",e); main.post(()->{ if(!isDestroyed()) searchStatus.setText(e.getMessage()); }); } }); },true);
        text(root,"Live search sends the selected city, your interests and past event feedback to your AI provider. Calendar appointments and raw health data are not included. Booking and payment stay on the event platform.");
        button(root,"Browse BookMyShow",()->open(new Intent(Intent.ACTION_VIEW,Uri.parse("https://in.bookmyshow.com/"))),false); button(root,"Browse Misfits clubs & meetups",()->open(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.misfits.net.in/city"))),false);
    }
    private void currentCity() {
        if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},84); return; }
        try { LocationManager manager=getSystemService(LocationManager.class); if(!manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { toast("Approximate location is unavailable. Enter a city or use a dated travel fact."); return; }
            CancellationSignal cancellation=new CancellationSignal(); main.postDelayed(cancellation::cancel,10000); manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,cancellation,getMainExecutor(),location->{ if(location==null) { toast("Could not determine a city. You can enter one."); return; } worker.submit(()->{ String city=""; try { var addresses=new Geocoder(this,Locale.getDefault()).getFromLocation(location.getLatitude(),location.getLongitude(),1); if(addresses!=null&&!addresses.isEmpty()) { var address=addresses.get(0); city=address.getLocality()!=null?address.getLocality():address.getSubAdminArea(); } } catch(Exception ignored) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_12",ignored);} String value=city; main.post(()->{ if(!isDestroyed()&&cityInput!=null) { if(value!=null&&!value.isBlank()) { cityInput.setText(value); searchStatus.setText("Using approximate current city: "+value+". No coordinates are sent to your AI."); } else toast("A city could not be resolved. Enter it manually."); } }); }); });
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_13",e); toast("Location could not be read. Enter a city or use your saved travel plans."); }
    }
    private void settings() {
        button(root,"Mood & monthly agent review settings",()->startActivity(new Intent(this,CoachActivity.class).putExtra("section","settings")),false);
        title(root,"Your rhythm, your choice."); JSONObject config=store.config();
        for(String kind:List.of("morning","night","weekly")) { Switch enabled=new Switch(this); enabled.setText(kind.substring(0,1).toUpperCase()+kind.substring(1)+" check-in"); enabled.setMinHeight(Ui.dp(this,48)); enabled.setChecked(config.optBoolean(kind+"_enabled",true)); enabled.setOnCheckedChangeListener((v,on)->setConfig(kind+"_enabled",on)); root.addView(enabled); String time=LifeStore.time(config,kind+"_time",kind.equals("morning")?"09:00":kind.equals("night")?"22:00":"15:00"); button(root,kind+" · "+time,()->{ LocalTime current=LocalTime.parse(time); new TimePickerDialog(this,(v,h,m)->{ setConfig(kind+"_time",String.format(Locale.ROOT,"%02d:%02d",h,m)); render(); },current.getHour(),current.getMinute(),false).show(); },false); }
        button(root,"Weekly day · "+DayOfWeek.of(config.optInt("weekly_day",7)),()->new AlertDialog.Builder(this).setTitle("Weekly review day").setItems(new String[]{"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"},(d,index)->{ setConfig("weekly_day",index+1); render(); }).show(),false);
        EditText target=field(root,"Your weekly activity target in minutes (0 = unset)",Integer.toString(config.optInt("weekly_minutes",0)),false); target.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText gap=field(root,"Social nudge after this many days without a log",Integer.toString(config.optInt("social_gap_days",14)),false); gap.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        button(root,"Save activity & social targets",()->{ try { int goal=Integer.parseInt(target.getText().toString()),days=Integer.parseInt(gap.getText().toString()); if(goal<0||goal>10080||days<1||days>90) throw new IllegalArgumentException(); store.change(UUID.randomUUID().toString(),state->{ state.getJSONObject("config").put("weekly_minutes",goal).put("social_gap_days",days); return "Targets saved."; }); RoutineReceiver.restore(this); outcome="updated"; toast("Targets saved."); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_14",e); toast("Use 0–10,080 activity minutes and a social gap of 1–90 days."); } },true);
        Switch socialGoal=new Switch(this); socialGoal.setText("Remind me when my social goal needs attention"); socialGoal.setChecked(config.optBoolean("social_goal",false)); socialGoal.setOnCheckedChangeListener((v,on)->{ if(on&&!store.config().has("social_goal_started")) setConfig("social_goal_started",LocalDate.now().toString()); setConfig("social_goal",on); }); root.addView(socialGoal);
        EditText cooldown=field(root,"Days between repeated social nudges",Integer.toString(config.optInt("social_cooldown_days",7)),false); cooldown.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        button(root,"Save nudge frequency",()->{ try { int days=Integer.parseInt(cooldown.getText().toString()); if(days<1||days>90) throw new IllegalArgumentException(); setConfig("social_cooldown_days",days); toast("Nudge frequency saved."); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_15",e); toast("Choose 1–90 days."); } },false);
        Switch learning=new Switch(this); learning.setText("Learn sourced profile facts from check-ins"); learning.setMinHeight(Ui.dp(this,48)); learning.setChecked(config.optBoolean("profile_learning",true)); learning.setOnCheckedChangeListener((v,on)->setConfig("profile_learning",on)); root.addView(learning);
        Switch sharing=new Switch(this); sharing.setText("Include upcoming calendar in AI requests"); sharing.setMinHeight(Ui.dp(this,48)); sharing.setChecked(config.optBoolean("share_calendar_with_ai",true)); sharing.setOnCheckedChangeListener((v,on)->setConfig("share_calendar_with_ai",on)); root.addView(sharing);
        text(root,"Check-ins use a separate notification channel. Exact-alarm and notification access are needed for reliable scheduled delivery; DND can silence this gentle channel. Your existing reminder alarms keep their own settings.");
        button(root,"Notification settings",()->open(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())),false); button(root,"Calendar access",()->show("calendar"),false); button(root,"Health Connect access",this::healthPermission,false); button(root,"Health data policy",()->show("privacy"),false);
    }
    private void setConfig(String key,Object value) { store.change(UUID.randomUUID().toString(),state->{ state.getJSONObject("config").put(key,value); return "Setting saved."; }); RoutineReceiver.restore(this); outcome="updated"; }
    private EditText field(LinearLayout parent,String label,String value,boolean multiline) { parent.addView(Ui.title(this,label,14,Ui.colors(this).ink)); EditText field=new EditText(this); field.setText(restoredDraft!=null?restoredDraft.getString(label,value):value); fields.put(label,field); field.setTextColor(Ui.colors(this).ink); field.setHintTextColor(Ui.colors(this).muted); field.setTextSize(16); field.setSingleLine(!multiline); if(multiline) { field.setMinLines(2); field.setMaxLines(5); } field.setContentDescription(label); field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(multiline?2000:400)}); field.setPadding(Ui.dp(this,14),Ui.dp(this,12),Ui.dp(this,14),Ui.dp(this,12)); field.setBackground(Ui.surface(this,Ui.colors(this).card,14,true)); parent.addView(field); return field; }
    private void text(LinearLayout parent,String text) { parent.addView(Ui.text(this,text,14,Ui.colors(this).muted)); }
    private void title(LinearLayout parent,String text) { parent.addView(Ui.title(this,text,23,Ui.colors(this).ink)); }
    private void button(LinearLayout parent,String title,Runnable action,boolean primary) { parent.addView(primary?Ui.button(this,title,action):Ui.secondary(this,title,action)); }
    private LinearLayout dialogBody() { LinearLayout body=Ui.column(this); int p=Ui.dp(this,18); body.setPadding(p,p,p,p); body.setBackgroundColor(Ui.colors(this).background); return body; }
    private void showDialog(LinearLayout body,String title) { ScrollView scroll=new ScrollView(this); scroll.addView(body); activeDialog=new AlertDialog.Builder(this).setTitle(title).setView(scroll).setNegativeButton("Cancel",null).show(); }
    private void speak(EditText target) { voiceTarget=target; try { startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true),85); } catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_16",e); toast("Speech input is unavailable; you can type instead."); } }
    private void open(Intent intent) { try { startActivity(intent); } catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_17",e); toast("This action is unavailable on this device."); } }
    private void toast(String message) { if(!isDestroyed()) Toast.makeText(this,message==null?"Could not complete this action.":message,Toast.LENGTH_LONG).show(); }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) { super.onRequestPermissionsResult(request,permissions,results); if(request==84&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) currentCity(); else render(); }
    @Override protected void onActivityResult(int request,int result,Intent data) { super.onActivityResult(request,result,data); if(result!=RESULT_OK||data==null) return;
        if(request==83) { try(var output=getContentResolver().openOutputStream(data.getData(),"w")) { if(output!=null) output.write(LifeStore.profileMarkdown(store.read()).getBytes(java.nio.charset.StandardCharsets.UTF_8)); toast("Current About me document exported."); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LifeActivity","catch_18",e); toast("Could not export the document."); } }
        if(request==85&&voiceTarget!=null) { var words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS); if(words!=null&&!words.isEmpty()) voiceTarget.setText(words.get(0)); }
    }
}
