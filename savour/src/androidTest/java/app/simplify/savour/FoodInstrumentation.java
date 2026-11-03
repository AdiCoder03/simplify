package app.simplify.savour;

import android.app.*;
import android.os.Bundle;
import java.util.*;

/** Synthetic fixtures in an isolated store. No real restaurants, links, purchases or user memories are changed. */
public final class FoodInstrumentation extends Instrumentation {
    private int count;
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    private void check(boolean value,String label) { if(!value) throw new AssertionError(label); }
    private void rejects(Runnable action,String label) { boolean rejected=false; try { action.run(); } catch(Exception e) { rejected=true; } check(rejected,label); }
    private void pass(String label) { count++; Bundle out=new Bundle(); out.putString("stream","PASS: "+label+"\n"); sendStatus(0,out); }
    private Dish dish(String name,String place,String outlet,String... tags) { Dish d=new Dish(); d.name=name; d.restaurant=place; d.outlet=outlet; d.rating=1; d.satisfied.addAll(List.of(tags)); return d; }
    @Override public void onStart() {
        Bundle result=new Bundle(); int code=Activity.RESULT_OK; var context=getTargetContext(); var prefs=context.getSharedPreferences("food_test",0); prefs.edit().clear().commit();
        try {
            LocalFoodRepository repository=new LocalFoodRepository(context,"food_test");
            Dish crisp=dish("TEST · Crispy paneer","TEST · Place","North","crunchy","spicy"); crisp.notes="Loved the crunch"; repository.save(crisp);
            crisp.notes="Still good, ask for less sauce"; repository.save(crisp);
            Dish saved=new LocalFoodRepository(context,"food_test").all().get(0); check(saved.id.equals(crisp.id)&&saved.history.length()==2&&saved.notes.contains("less sauce"),"Durable distinct outlet and feedback history");
            Dish bad=dish("TEST · Bad","TEST · Place","North","spicy"); bad.disliked.add("spicy"); rejects(()->repository.save(bad),"Contradictory feedback rejected"); check(repository.all().size()==1,"Invalid edits do not overwrite existing memories");
            pass("Versioned local memories, stable IDs, experience history and invalid-edit preservation");

            Dish oily=dish("TEST · Oily crisp","Spicy","South","crunchy","spicy"); oily.disliked.add("greasy");
            Dish inferred=dish("TEST · Spicy pizza","Other","East"); inferred.suggested.addAll(List.of("spicy","crunchy"));
            Dish hated=dish("TEST · Hated","Other","West","spicy","crunchy"); hated.rating=-1;
            List<Dish> data=List.of(crisp,oily,inferred,hated);
            var matches=TasteMatcher.find(data,"crunchy and spicy","",true); check(matches.size()==3&&matches.get(0).dish!=inferred&&matches.get(matches.size()-1).dish==inferred,"User-confirmed tastes outrank suggestions; disliked dishes excluded");
            check(TasteMatcher.find(data,"crunchy and spicy but not greasy","",true).stream().noneMatch(m->m.dish==oily),"Reported greasy aspect is excluded");
            check(TasteMatcher.find(data,"spicy from TEST · Place","",true).size()==1,"Explicit restaurant filtering");
            check(TasteMatcher.find(data,"crunchy",crisp.place(),true).size()==1,"Outlet filter remains exact");
            check(TasteMatcher.find(data,"spicy pizza","",true).size()==1,"Dish type is retained alongside taste tags");
            check(TasteMatcher.find(data,"crunchy from TEST · Place North","",true).size()==1,"Spoken outlet constraint is retained");
            pass("Craving ranking, inferred-vs-confirmed evidence, negative tastes and outlet filters");

            OrderingLinks.validate("https://www.swiggy.com/city/test/restaurant","swiggy"); OrderingLinks.validate("https://www.zomato.com/test/restaurant","zomato");
            for(String url:List.of("javascript:alert(1)","http://swiggy.com/test","https://swiggy.com.evil.invalid/test","https://swiggy.com@evil.invalid/test","https://www.swiggy.com:444/test")) rejects(()->OrderingLinks.validate(url,"swiggy"),"Untrusted link rejected");
            pass("Official HTTPS ordering-link boundary without checkout or payment execution");

            String id=UUID.randomUUID().toString(); HandoffActivity.validate(1,id,"I am craving crunchy food");
            rejects(()->HandoffActivity.validate(2,id,"food"),"Wrong handoff version"); rejects(()->HandoffActivity.validate(1,"not-id","food"),"Malformed request ID"); rejects(()->HandoffActivity.validate(1,id,"x".repeat(2001)),"Oversized handoff");
            Dish parsed=FoodActivity.interpretCapture("Remember I loved Crispy Paneer from TEST Place."); check(parsed!=null&&parsed.name.equals("Crispy Paneer")&&parsed.restaurant.equals("TEST Place")&&parsed.rating==1,"Explicit feedback can prefill review form");
            check(FoodActivity.interpretCapture("I am craving something crunchy")==null,"Search is not silently saved as a taste memory");
            pass("Versioned handoff validation and capture prefill without automatic writes");

            prefs.edit().putString("data","broken").commit(); rejects(repository::all,"Corrupt store reports failure"); check(prefs.getString("data","").equals("broken"),"Unreadable data is preserved");
            pass("Storage corruption fails closed without resetting food history");
            for(String theme:app.simplify.design.AppAppearance.IDS) for(boolean dark:new boolean[]{false,true}) { var palette=app.simplify.design.AppAppearance.palette(theme,dark,"","");check(palette.dark==dark,"Theme mode: "+theme);for(int surface:new int[]{palette.background,palette.card}) {check(app.simplify.design.AppAppearance.contrast(palette.ink,surface)>=4.5,"Body contrast");check(app.simplify.design.AppAppearance.contrast(palette.muted,surface)>=4.5,"Secondary contrast");}check(app.simplify.design.AppAppearance.contrast(palette.onAccent,palette.accent)>=4.5,"Button contrast"); }
            check(app.simplify.design.AppAppearance.prefs(context).contains("mode")||app.simplify.design.AppAppearance.dark(context),"Dark mode defaults on");pass("Shared paired light/dark palettes, readable controls and dark default");
            pass(FoodUiChecks.run(this));
            result.putString("stream","\n"+count+" Savour integration groups passed.\n");
        } catch(Throwable error) { code=Activity.RESULT_CANCELED; result.putString("stream","FAIL: "+error+"\n"+android.util.Log.getStackTraceString(error)); }
        finally { prefs.edit().clear().commit(); }
        finish(code,result);
    }
}
