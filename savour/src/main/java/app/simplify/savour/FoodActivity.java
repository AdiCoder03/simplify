package app.simplify.savour;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.speech.RecognizerIntent;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.regex.*;

/** Local food-memory UI; no account, network permission, embedded model key or automatic purchase. */
public final class FoodActivity extends FoodThemedActivity {
    private FoodRepository repository; private LinearLayout results; private EditText search;
    private String query="",place="",requestId="",outcome="reviewed"; private boolean likedOnly=true;
    private final Handler main=new Handler(Looper.getMainLooper()); private final Runnable update=this::showResults;
    private Dialog editor; private Dish editing; private Runnable captureEditor;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); repository=new LocalFoodRepository(this);
        boolean internal=getPackageName().equals(getCallingPackage()); requestId=internal?getIntent().getStringExtra("request_id"):""; if(requestId==null) requestId="";
        if(state!=null) { query=state.getString("query",""); place=state.getString("place",""); likedOnly=state.getBoolean("liked_only",true); outcome=state.getString("outcome","reviewed"); }
        String incoming=state==null&&internal?getIntent().getStringExtra("prompt"):null;
        if(incoming!=null) query=incoming;
        render();
        if(state!=null&&state.containsKey("editor")) { try { Dish draft=Dish.from(new JSONObject(state.getString("editor"))); main.post(()->edit(draft)); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_1",e); toast("The unsaved draft could not be restored."); } }
        else if(incoming!=null) { Dish capture=interpretCapture(incoming); if(capture!=null) main.post(()->edit(capture)); }
    }
    @Override protected void onSaveInstanceState(Bundle state) { state.putString("query",query); state.putString("place",place); state.putBoolean("liked_only",likedOnly); state.putString("outcome",outcome); if(editor!=null&&editor.isShowing()&&captureEditor!=null) { captureEditor.run(); state.putString("editor",editing.json().toString()); } super.onSaveInstanceState(state); }
    @Override protected void onDestroy() { main.removeCallbacksAndMessages(null); if(editor!=null) editor.dismiss(); super.onDestroy(); }
    private void render() {
        LinearLayout shell=FoodUi.column(this);shell.setBackgroundColor(FoodUi.colors(this).background);setContentView(shell);FoodUi.bars(this);int p=FoodUi.dp(this,24);
        shell.setOnApplyWindowInsetsListener((v,i)->{var bars=i.getInsets(WindowInsets.Type.systemBars());shell.setPadding(0,bars.top,0,Math.max(bars.bottom,i.getInsets(WindowInsets.Type.ime()).bottom));return i;});
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(p,FoodUi.dp(this,8),p,FoodUi.dp(this,12));header.addView(FoodUi.title(this,"savour.",29,FoodUi.colors(this).ink),new LinearLayout.LayoutParams(0,-2,1));View menu=FoodUi.icon(this,"menu","Savour menu",()->{});menu.setOnClickListener(v->menu(v));header.addView(menu);shell.addView(header);
        LinearLayout intro=FoodUi.column(this);intro.setPadding(p,FoodUi.dp(this,12),p,FoodUi.dp(this,8));intro.addView(FoodUi.title(this,"What sounds good?",27,FoodUi.colors(this).ink));intro.addView(FoodUi.text(this,"Find a craving. Rediscover a favourite.",14,FoodUi.colors(this).muted));intro.addView(space(20));
        if(!requestId.isEmpty()){TextView back=FoodUi.text(this,"‹  Back to Simplify",14,FoodUi.colors(this).accentText);back.setMinHeight(FoodUi.dp(this,48));back.setGravity(Gravity.CENTER_VERTICAL);back.setOnClickListener(v->finish());intro.addView(back);}
        LinearLayout searchRow=new LinearLayout(this);searchRow.setGravity(Gravity.CENTER_VERTICAL);searchRow.setPadding(FoodUi.dp(this,4),FoodUi.dp(this,4),FoodUi.dp(this,8),FoodUi.dp(this,4));searchRow.setBackground(FoodUi.shape(FoodUi.colors(this).card,FoodUi.dp(this,24)));searchRow.addView(FoodUi.icon(this,"mic","Speak a craving",this::speak));
        search=new EditText(this);search.setText(query);search.setHint("Crunchy, comforting, a favourite dish…");search.setTextSize(15);search.setTextColor(FoodUi.colors(this).ink);search.setHintTextColor(FoodUi.colors(this).muted);search.setSingleLine();search.setContentDescription("Search cravings or dishes");search.setPadding(FoodUi.dp(this,8),FoodUi.dp(this,14),FoodUi.dp(this,8),FoodUi.dp(this,14));search.setBackgroundColor(Color.TRANSPARENT);searchRow.addView(search,new LinearLayout.LayoutParams(0,-2,1));intro.addView(searchRow);intro.addView(space(12));
        TextView filter=FoodUi.text(this,(likedOnly?"Liked dishes":"All feedback")+"  ·  "+(place.isEmpty()?"All places":place)+"  ▾",12,FoodUi.colors(this).muted);filter.setMinHeight(FoodUi.dp(this,44));filter.setGravity(Gravity.CENTER_VERTICAL);filter.setContentDescription("Food search filters");filter.setOnClickListener(this::menu);intro.addView(filter);shell.addView(intro);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);results=FoodUi.column(this);results.setPadding(p,FoodUi.dp(this,8),p,FoodUi.dp(this,16));scroll.addView(results);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bottom=FoodUi.column(this);bottom.setPadding(p,FoodUi.dp(this,16),p,FoodUi.dp(this,12));bottom.addView(FoodUi.button(this,"+  Remember a dish",()->edit(new Dish()),true));shell.addView(bottom);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){query=s.toString();main.removeCallbacks(update);main.postDelayed(update,180);}public void afterTextChanged(Editable e){}});
        search.setOnEditorActionListener((v,action,event)->{showResults();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();return true;});shell.setFocusableInTouchMode(true);shell.requestFocus();showResults();
    }
    private void menu(View anchor){PopupMenu popup=new PopupMenu(this,anchor);popup.getMenu().add("Remember a dish").setOnMenuItemClickListener(i->{edit(new Dish());return true;});popup.getMenu().add("Restaurant & outlet").setOnMenuItemClickListener(i->{choosePlace();return true;});popup.getMenu().add("Only dishes I liked").setCheckable(true).setChecked(likedOnly).setOnMenuItemClickListener(i->{likedOnly=!likedOnly;render();return true;});popup.getMenu().add("My taste profile").setOnMenuItemClickListener(i->{preferences();return true;});popup.getMenu().add("Appearance").setOnMenuItemClickListener(i->{startActivity(new Intent(this,FoodAppearanceActivity.class));return true;});popup.getMenu().add("Clear search & filters").setOnMenuItemClickListener(i->{query="";place="";likedOnly=true;render();return true;});popup.show();}
    private View space(int n) { View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,FoodUi.dp(this,n))); return v; }
    private void showResults() {
        if(results==null||isDestroyed()) return; results.removeAllViews();
        try {
            List<Dish> all=repository.all(); List<TasteMatcher.Match> found=TasteMatcher.find(all,query,place,likedOnly);
            results.addView(FoodUi.text(this,found.size()+" food memories"+(query.isBlank()?"":" · matched to your request"),13,FoodUi.colors(this).muted));
            if(found.isEmpty()) { LinearLayout empty=FoodUi.card(this,results); empty.addView(FoodUi.title(this,all.isEmpty()?"Your next favourite starts here.":"No saved match yet.",23,FoodUi.colors(this).ink)); empty.addView(FoodUi.text(this,all.isEmpty()?"Save a dish, its exact outlet, what you liked and what you didn’t. Next time, search by the feeling you want.":"Try fewer cravings, another place, or include dishes you didn’t like. Savour only recommends from your saved memories.",15,FoodUi.colors(this).muted)); }
            for(TasteMatcher.Match match:found) {
                Dish d=match.dish; LinearLayout card=FoodUi.card(this,results); card.addView(FoodUi.text(this,d.rating==1?"♥  LIKED":d.rating<0?"DIDN’T LIKE":"NEUTRAL",11,FoodUi.colors(this).accentText)); card.addView(FoodUi.title(this,d.name,21,FoodUi.colors(this).ink)); card.addView(FoodUi.text(this,d.place(),14,FoodUi.colors(this).muted)); card.addView(FoodUi.text(this,match.reason,13,FoodUi.colors(this).muted)); card.addView(FoodUi.button(this,"Review & order",()->detail(d),false));
            }
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_2",e); results.addView(FoodUi.text(this,e.getMessage(),15,FoodUi.colors(this).accentText)); }
    }
    private void choosePlace() {
        try { TreeSet<String> places=new TreeSet<>(); for(Dish d:repository.all()) places.add(d.place()); List<String> options=new ArrayList<>(List.of("All places")); options.addAll(places); new AlertDialog.Builder(this).setTitle("Choose a restaurant & outlet").setItems(options.toArray(new String[0]),(dialog,index)->{ place=index==0?"":options.get(index); render(); }).show(); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_3",e); toast(e.getMessage()); }
    }
    private void detail(Dish d) {
        final Dialog[] detail={null};
        LinearLayout body=FoodUi.column(this); int p=FoodUi.dp(this,18); body.setPadding(p,p,p,p); ScrollView scroll=new ScrollView(this); scroll.addView(body);
        body.addView(FoodUi.title(this,d.name,25,FoodUi.colors(this).ink)); body.addView(FoodUi.text(this,d.place(),15,FoodUi.colors(this).muted));
        body.addView(FoodUi.text(this,"Satisfied: "+join(d.satisfied)+"\nDidn’t work: "+join(d.disliked)+"\nSuggested only: "+join(d.suggested),14,FoodUi.colors(this).muted));
        body.addView(FoodUi.text(this,d.notes.isBlank()?"No tasting notes yet.":d.notes,16,FoodUi.colors(this).ink));
        body.addView(FoodUi.button(this,"Edit memory / add feedback",()->{ if(detail[0]!=null) detail[0].dismiss(); edit(d); },false));
        if(!d.swiggy.isBlank()) body.addView(FoodUi.button(this,"Open restaurant on Swiggy",()->order(d.swiggy,"swiggy"),true));
        if(!d.zomato.isBlank()) body.addView(FoodUi.button(this,"Open restaurant on Zomato",()->order(d.zomato,"zomato"),true));
        body.addView(FoodUi.text(this,"Ordering opens your saved restaurant or dish link. Review the live menu, address and payment there. Savour does not place or pay for an order.",13,FoodUi.colors(this).muted));
        if(d.swiggy.isBlank()&&d.zomato.isBlank()) body.addView(FoodUi.text(this,"Add a full Swiggy or Zomato restaurant link in Edit to order from this memory.",14,FoodUi.colors(this).accentText));
        if(d.history.length()>1) { body.addView(FoodUi.title(this,"Past feedback",18,FoodUi.colors(this).ink)); for(int i=d.history.length()-2;i>=Math.max(0,d.history.length()-5);i--) { JSONObject event=d.history.optJSONObject(i); if(event!=null) body.addView(FoodUi.text(this,new java.text.SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(new Date(event.optLong("at")))+" · "+event.optString("notes",""),13,FoodUi.colors(this).muted)); } }
        body.addView(FoodUi.button(this,"Delete memory",()->new AlertDialog.Builder(this).setTitle("Delete this food memory?").setMessage(d.name+" at "+d.place()).setNegativeButton("Keep",null).setPositiveButton("Delete",(dialog,which)->{ try { repository.remove(d.id); if(detail[0]!=null) detail[0].dismiss(); showResults(); toast("Memory deleted."); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_4",e); toast(e.getMessage()); } }).show(),false));
        detail[0]=new AlertDialog.Builder(this).setView(scroll).setPositiveButton("Done",null).show();
    }
    private void edit(Dish original) {
        try {
            Dish draft=Dish.from(original.json()); if(editor!=null) editor.dismiss(); Dialog dialog=new Dialog(this); editor=dialog; editing=draft; LinearLayout body=FoodUi.column(this); int p=FoodUi.dp(this,22); body.setPadding(p,p,p,p); body.setBackgroundColor(FoodUi.colors(this).background);
            body.addView(FoodUi.title(this,"A dish worth remembering.",25,FoodUi.colors(this).ink));
            EditText name=FoodUi.field(this,body,"Dish",draft.name,false),restaurant=FoodUi.field(this,body,"Restaurant",draft.restaurant,false),outlet=FoodUi.field(this,body,"Outlet / area",draft.outlet,false);
            Spinner rating=new Spinner(this); rating.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"I liked it","Neutral / not tried","I didn’t like it"})); rating.setSelection(draft.rating==1?0:draft.rating==0?1:2); rating.setContentDescription("Overall rating"); body.addView(rating);
            EditText notes=FoodUi.field(this,body,"What worked, what didn’t, customisations",draft.notes,true);
            body.addView(FoodUi.title(this,"Cravings it actually satisfied",17,FoodUi.colors(this).ink)); body.addView(FoodUi.text(this,"Choose from your own experience. Name-based suggestions are shown separately and are not treated as confirmed.",13,FoodUi.colors(this).muted));
            Map<String,CheckBox> positive=tags(body,draft.satisfied,"Choose satisfied cravings");
            body.addView(FoodUi.title(this,"Aspects you didn’t like",17,FoodUi.colors(this).ink)); Map<String,CheckBox> negative=tags(body,draft.disliked,"Choose disliked aspects");
            TextView suggested=FoodUi.text(this,"Suggested only: "+join(draft.suggested),13,FoodUi.colors(this).muted); body.addView(suggested);
            body.addView(FoodUi.button(this,"Suggest tags from dish name",()->{ draft.suggested.clear(); draft.suggested.addAll(TasteMatcher.suggest(name.getText().toString())); suggested.setText("Suggested only: "+join(draft.suggested)+". Tick confirmed tastes above after trying it."); },false));
            EditText swiggy=FoodUi.field(this,body,"Swiggy restaurant / dish link (optional)",draft.swiggy,false),zomato=FoodUi.field(this,body,"Zomato restaurant / dish link (optional)",draft.zomato,false);
            captureEditor=()->{
                draft.name=name.getText().toString().trim(); draft.restaurant=restaurant.getText().toString().trim(); draft.outlet=outlet.getText().toString().trim(); draft.notes=notes.getText().toString().trim(); draft.rating=rating.getSelectedItemPosition()==0?1:rating.getSelectedItemPosition()==1?0:-1;
                draft.satisfied.clear(); draft.disliked.clear(); positive.forEach((tag,box)->{ if(box.isChecked()) draft.satisfied.add(tag); }); negative.forEach((tag,box)->{ if(box.isChecked()) draft.disliked.add(tag); }); draft.suggested.removeAll(draft.satisfied); draft.suggested.removeAll(draft.disliked); draft.swiggy=swiggy.getText().toString().trim(); draft.zomato=zomato.getText().toString().trim();
            };
            body.addView(FoodUi.button(this,"Save memory",()->{
                try {
                    captureEditor.run(); repository.save(draft); outcome="saved"; query=""; place=""; if(draft.rating!=1) likedOnly=false; dialog.dismiss(); render(); toast("Taste remembered.");
                } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_5",e); toast(e.getMessage()); }
            },true));
            body.addView(FoodUi.button(this,"Cancel",dialog::dismiss,false)); ScrollView scroll=new ScrollView(this); scroll.addView(body); dialog.setContentView(scroll); dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent); dialog.show(); dialog.getWindow().setLayout(-1,-1); dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            body.setOnApplyWindowInsetsListener((v,insets)->{ var bars=insets.getInsets(WindowInsets.Type.systemBars()); body.setPadding(p,p+bars.top,p,p+Math.max(bars.bottom,insets.getInsets(WindowInsets.Type.ime()).bottom)); return insets; });
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_6",e); toast(e.getMessage()); }
    }
    private Map<String,CheckBox> tags(LinearLayout parent,Set<String> selected,String label) {
        Map<String,CheckBox> out=new LinkedHashMap<>(); for(String tag:TasteMatcher.TAGS) { CheckBox box=new CheckBox(this); box.setChecked(selected.contains(tag)); out.put(tag,box); }
        Button choose=FoodUi.button(this,label+(selected.isEmpty()?"":" · "+String.join(", ",selected)),()->{},false);
        choose.setOnClickListener(v->{ boolean[] checked=new boolean[TasteMatcher.TAGS.size()]; for(int i=0;i<checked.length;i++) checked[i]=out.get(TasteMatcher.TAGS.get(i)).isChecked();
            new AlertDialog.Builder(this).setTitle(label).setMultiChoiceItems(TasteMatcher.TAGS.toArray(new String[0]),checked,(d,index,on)->checked[index]=on).setNegativeButton("Cancel",null).setPositiveButton("Done",(d,which)->{ List<String> names=new ArrayList<>(); for(int i=0;i<checked.length;i++) { out.get(TasteMatcher.TAGS.get(i)).setChecked(checked[i]); if(checked[i]) names.add(TasteMatcher.TAGS.get(i)); } choose.setText(names.isEmpty()?label:String.join(", ",names)); }).show(); }); parent.addView(choose); return out;
    }
    private void preferences() {
        try { Map<String,Integer> yes=new TreeMap<>(),no=new TreeMap<>(); for(Dish d:repository.all()) { if(d.rating==1) for(String tag:d.satisfied) yes.merge(tag,1,Integer::sum); for(String tag:d.disliked) no.merge(tag,1,Integer::sum); }
            new AlertDialog.Builder(this).setTitle("Your taste, in your words").setMessage("Confirmed in liked dishes:\n"+counts(yes)+"\n\nAspects you disliked:\n"+counts(no)+"\n\nSuggestions are estimates from names, not facts about ingredients or your experience. Your saved food memories stay in Savour on this phone. Simplify receives only handoff completion status.").setPositiveButton("Done",null).show();
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_7",e); toast(e.getMessage()); }
    }
    private static String counts(Map<String,Integer> data) { if(data.isEmpty()) return "No feedback yet."; StringBuilder s=new StringBuilder(); data.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed()).limit(8).forEach(e->s.append(e.getKey()).append(" · ").append(e.getValue()).append('\n')); return s.toString().trim(); }
    private void order(String url,String platform) { try { OrderingLinks.open(this,url,platform); outcome="opened_link"; } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_8",e); toast(e.getMessage()==null?"No app can open this link.":e.getMessage()); } }
    private void speak() { try { startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true).putExtra(RecognizerIntent.EXTRA_PROMPT,"What are you craving?"),42); } catch(ActivityNotFoundException e) {app.simplify.diagnostics.FailureLog.capture("FoodActivity","catch_9",e); toast("Speech isn’t available. Type your craving instead."); } }
    @Override protected void onActivityResult(int request,int result,Intent data) { super.onActivityResult(request,result,data); if(request==42&&result==RESULT_OK&&data!=null) { var words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS); if(words!=null&&!words.isEmpty()) { query=words.get(0); search.setText(query); showResults(); } } }
    @Override public void finish() { if(requestId!=null&&!requestId.isEmpty()) setResult(RESULT_OK,new Intent().putExtra("request_id",requestId).putExtra("outcome",outcome)); super.finish(); }
    private static String join(Set<String> tags) { return tags.isEmpty()?"not recorded":String.join(", ",tags); }
    private void toast(String text) { Toast.makeText(this,text,Toast.LENGTH_LONG).show(); }
    static Dish interpretCapture(String text) {
        Matcher match=Pattern.compile("(?i)(?:remember(?: that)?\\s+)?I\\s+(loved|liked|disliked|hated)\\s+(.+?)\\s+(?:from|at)\\s+([^.!]+)").matcher(text);
        if(!match.find()) return null; Dish d=new Dish(); d.name=match.group(2).trim(); d.restaurant=match.group(3).trim(); d.rating=Set.of("hated","disliked").contains(match.group(1).toLowerCase(Locale.ROOT))?-1:1; d.notes=text; d.suggested.addAll(TasteMatcher.suggest(d.name)); return d;
    }
}
