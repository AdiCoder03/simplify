package app.still;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.widget.*;
import app.still.integrations.*;
import app.simplify.diagnostics.FailureLog;
import org.json.*;
import java.time.*;
import java.util.*;

/** Approved one-time connection UI. External callers cannot identify themselves through extras. */
public final class ConnectionsActivity extends ThemedActivity {
    private AgentGrantStore grants;private String external,selected;private Set<String> requested=new TreeSet<>();
    private Set<String> restoredChecks;private final Map<String,CheckBox> choices=new LinkedHashMap<>();
    @Override public void onCreate(Bundle state){super.onCreate(state);grants=new AgentGrantStore(this);external=getCallingPackage();if(getPackageName().equals(external))external=null;
        try{
            if(external!=null){selected=external;ArrayList<String> scopes=getIntent().getStringArrayListExtra("requested_scopes");if(scopes!=null)requested.addAll(scopes);validate(requested);}
            if(state!=null){selected=state.getString("selected",selected);ArrayList<String> scopes=state.getStringArrayList("scopes");if(scopes!=null){requested.clear();requested.addAll(scopes);}validate(requested);ArrayList<String> checked=state.getStringArrayList("checked");if(checked!=null)restoredChecks=new HashSet<>(checked);}
            if(selected==null)overview();else consent(selected,requested);
        }catch(Exception failure){FailureLog.capture("connections","open",failure);LinearLayout root=header();root.addView(Ui.text(this,"This connection request could not be verified. Open your agent and try again.",15,Ui.colors(this).ink));}
    }
    @Override protected void onSaveInstanceState(Bundle state){state.putString("selected",selected);state.putStringArrayList("scopes",new ArrayList<>(requested));if(!choices.isEmpty()){ArrayList<String> checked=new ArrayList<>();for(var entry:choices.entrySet())if(entry.getValue().isChecked())checked.add(entry.getKey());state.putStringArrayList("checked",checked);}super.onSaveInstanceState(state);}
    private static void validate(Set<String> scopes)throws Exception{if(scopes.size()>32||!CapabilityCatalog.scopes().containsAll(scopes))throw new IllegalArgumentException("Unknown agent scope");}
    private LinearLayout header(){choices.clear();LinearLayout root=Ui.screen(this),row=Ui.row(this);android.view.View back=Ui.icon(this,"close",Ui.colors(this).ink,()->{if(external!=null||selected==null)finish();else{selected=null;overview();}});back.setContentDescription("Back");row.addView(back);row.addView(Ui.title(this,"Connections",26,Ui.colors(this).ink));root.addView(row);root.addView(Ui.space(this,12));return root;}
    private String label(String pkg)throws PackageManager.NameNotFoundException{String value=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString().replaceAll("[\\p{Cntrl}\\p{Cf}]","").trim();return value.substring(0,Math.min(value.length(),80));}
    private void overview(){try{
        LinearLayout root=header();root.addView(Ui.text(this,"Use Simplify with your agent. Approve access once, then stay in the interface you prefer.",15,Ui.colors(this).muted));
        JSONObject saved=grants.connections();Set<String> shown=new HashSet<>();boolean found=false;
        for(var resolved:getPackageManager().queryIntentServices(new Intent("app.simplify.AGENT_CLIENT"),PackageManager.GET_META_DATA)){
            if(resolved.serviceInfo==null)continue;String pkg=resolved.serviceInfo.packageName;if(!shown.add(pkg))continue;found=true;Set<String> scopes=new TreeSet<>();Bundle metadata=resolved.serviceInfo.metaData;
            if(metadata!=null){String text=metadata.getString("app.simplify.requested_scopes","");for(String scope:text.split(","))if(!scope.isBlank())scopes.add(scope.trim());}
            JSONObject prior=saved.optJSONObject(pkg);if(scopes.isEmpty()&&prior!=null){JSONArray list=prior.optJSONArray("scopes");if(list!=null)for(int i=0;i<list.length();i++)scopes.add(list.getString(i));}
            addConnection(root,pkg,scopes,prior);
        }
        Iterator<String> keys=saved.keys();while(keys.hasNext()){String pkg=keys.next();if(!shown.add(pkg))continue;found=true;JSONObject prior=saved.getJSONObject(pkg);Set<String> scopes=new TreeSet<>();JSONArray list=prior.getJSONArray("scopes");for(int i=0;i<list.length();i++)scopes.add(list.getString(i));addConnection(root,pkg,scopes,prior);}
        if(!found)root.addView(Ui.text(this,"No compatible agent has requested access yet. An agent needs the Simplify/MCP Android adapter to connect; installing an unrelated agent does not connect it automatically.",15,Ui.colors(this).ink));
    }catch(Exception failure){FailureLog.capture("connections","list",failure);toast("Could not load connections. Your permissions were not changed.");}}
    private void addConnection(LinearLayout root,String pkg,Set<String> scopes,JSONObject prior)throws Exception{
        LinearLayout card=Ui.card(this,root);String name;try{name=label(pkg);}catch(PackageManager.NameNotFoundException absent){FailureLog.capture("connections","missing_client",absent);name=pkg;}
        card.addView(Ui.title(this,name,20,Ui.colors(this).ink));card.addView(Ui.text(this,pkg,12,Ui.colors(this).muted));
        boolean approved=prior!=null&&!prior.optBoolean("revoked")&&prior.optLong("expires")>System.currentTimeMillis();
        if(approved)try{approved=prior.optString("signer").equals(grants.signer(pkg));}catch(Exception changed){FailureLog.capture("connections","identity",changed);approved=false;}
        card.addView(Ui.text(this,approved?"Access approved":prior==null?"Not connected":prior.optBoolean("revoked")?"Disconnected":"Approval expired or app identity changed",13,Ui.colors(this).muted));
        card.addView(Ui.secondary(this,"Review access",()->{selected=pkg;requested=new TreeSet<>(scopes);consent(pkg,requested);}));
        if(prior!=null&&!prior.optBoolean("revoked"))card.addView(Ui.secondary(this,"Disconnect",()->disconnect(pkg)));
    }
    private static String group(String scope){return switch(scope.split(":")[0]){case "reminders"->"Reminders";case "documents"->"Your documents";case "models"->"Online model use";case "web"->"Live web searches";case "location"->"Search location context";case "diagnostics"->"Failure diagnostics";case "routines"->"Check-in schedules and settings";case "profile"->"About you";case "checkins"->"Daily check-in notes";case "reviews"->"Weekly life review";default->scope.split(":")[0].replace('_',' ');};}
    private void consent(String pkg,Set<String> scopes){try{
        validate(scopes);LinearLayout root=header();String signer=grants.signer(pkg);root.addView(Ui.title(this,"Use Simplify with "+label(pkg),24,Ui.colors(this).ink));root.addView(Ui.text(this,pkg,13,Ui.colors(this).muted));
        root.addView(Ui.text(this,"This agent is asking to use:",15,Ui.colors(this).ink));
        for(String scope:scopes){CheckBox choice=new CheckBox(this);choice.setText(group(scope)+" · "+(scope.endsWith(":read")?"Read":scope.endsWith(":write")?"Change":"Use"));choice.setTextColor(Ui.colors(this).ink);choice.setMinHeight(Ui.dp(this,48));choice.setChecked(restoredChecks==null||restoredChecks.contains(scope));choice.setContentDescription("Approve "+scope);choices.put(scope,choice);root.addView(choice);}restoredChecks=null;
        if(scopes.isEmpty())root.addView(Ui.text(this,"No personal feature access was requested. This agent can still discover add-ons.",15,Ui.colors(this).muted));
        if(scopes.contains("location:read"))root.addView(Ui.text(this,"Location access lets approved searches use your approximate current city or dated travel facts. Android location permission is separate. There is no background tracking.",14,Ui.colors(this).muted));
        if(scopes.contains("models:invoke"))root.addView(Ui.text(this,"Online model access can run approved web searches and enable profile learning. Search queries and selected city context may be sent to your configured provider; model credentials are never shared with this agent.",14,Ui.colors(this).muted));
        root.addView(Ui.space(this,12));root.addView(Ui.text(this,"Use these features in your agent’s own interface. Approval lasts 90 days; you can disconnect it whenever you want. Your agent controls its own processing of data you allow it to read.",14,Ui.colors(this).muted));
        root.addView(Ui.text(this,"Installed app identity · SHA-256\n"+signer,11,Ui.colors(this).muted));
        Button allow=Ui.button(this,"Allow access",()->{try{
            Set<String> allowed=new TreeSet<>();for(var choice:choices.entrySet())if(choice.getValue().isChecked())allowed.add(choice.getKey());if(allowed.isEmpty()){toast("Choose the access you want to allow, or go back.");return;}
            long expires=System.currentTimeMillis()+90L*86400000;grants.grant(pkg,allowed,expires,signer);
            if(external!=null){setResult(RESULT_OK,new Intent().putStringArrayListExtra("approved_scopes",new ArrayList<>(allowed)).putExtra("expires",expires));finish();}else{toast("Access approved.");selected=null;overview();}
        }catch(Exception failure){FailureLog.capture("connections","approve",failure);toast("Access was not approved. The app may have changed; review the connection again.");}});allow.setEnabled(!scopes.isEmpty());root.addView(allow);
        JSONObject current=grants.connections().optJSONObject(pkg);if(current!=null){root.addView(Ui.text(this,"Last approval: "+Instant.ofEpochMilli(current.optLong("approved_at")).atZone(ZoneId.systemDefault()).toLocalDate()+"\nExpires: "+Instant.ofEpochMilli(current.optLong("expires")).atZone(ZoneId.systemDefault()).toLocalDate(),12,Ui.colors(this).muted));if(!current.optBoolean("revoked"))root.addView(Ui.secondary(this,"Disconnect",()->disconnect(pkg)));}
    }catch(Exception failure){FailureLog.capture("connections","review",failure);toast("This app’s identity could not be verified. No access was granted.");}}
    private void disconnect(String pkg){try{grants.revoke(pkg);toast("Disconnected. New requests are blocked; already completed actions stay saved.");if(external!=null)finish();else{selected=null;overview();}}catch(Exception failure){FailureLog.capture("connections","revoke",failure);toast("Could not save the disconnection. Please try again.");}}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}
