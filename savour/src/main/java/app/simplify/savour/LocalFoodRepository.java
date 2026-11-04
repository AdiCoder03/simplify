package app.simplify.savour;

import android.content.*;
import org.json.*;
import java.util.*;

/** Private, synchronous, versioned local store. Invalid edits and read failures preserve existing data. */
public final class LocalFoodRepository implements FoodRepository {
    private final SharedPreferences prefs;
    public LocalFoodRepository(Context c) { this(c,"food_memories"); }
    public LocalFoodRepository(Context c,String name) { prefs=c.getSharedPreferences(name,0); }
    public synchronized List<Dish> all() {
        try {
            JSONObject root=new JSONObject(prefs.getString("data","{\"version\":1,\"dishes\":[]}")); if(root.getInt("version")!=1) throw new IllegalStateException("Unsupported food storage version.");
            List<Dish> out=new ArrayList<>(); JSONArray data=root.getJSONArray("dishes"); for(int i=0;i<data.length();i++) out.add(Dish.from(data.getJSONObject(i))); out.sort(Comparator.comparingLong((Dish d)->d.updated).reversed()); return out;
        } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("LocalFoodRepository","catch_1",e); throw new IllegalStateException("Food memories could not be read. Existing data is preserved."); }
    }
    public synchronized void save(Dish dish) {
        validate(dish); List<Dish> data=all(); Dish old=data.stream().filter(d->d.id.equals(dish.id)).findFirst().orElse(null);
        try {
            // History is loaded from the store, never trusted from an incoming editor or handoff.
            JSONArray history=old==null?new JSONArray():new JSONArray(old.history.toString());
            history.put(new JSONObject().put("at",System.currentTimeMillis()).put("rating",dish.rating).put("notes",dish.notes).put("satisfied",new JSONArray(dish.satisfied)).put("disliked",new JSONArray(dish.disliked)));
            JSONArray bounded=new JSONArray(); for(int i=Math.max(0,history.length()-50);i<history.length();i++) bounded.put(history.get(i));
            Dish saved=Dish.from(dish.json()); saved.history=bounded; saved.updated=System.currentTimeMillis(); data.removeIf(d->d.id.equals(saved.id)); data.add(saved); commit(data);
        } catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("LocalFoodRepository","catch_2",e); throw new IllegalStateException("Could not save this memory."); }
    }
    public synchronized void remove(String id) { UUID.fromString(id); List<Dish> data=all(); data.removeIf(d->d.id.equals(id)); commit(data); }
    private void commit(List<Dish> data) {
        if(data.size()>2000) throw new IllegalStateException("This build supports up to 2,000 dish memories.");
        try { JSONArray array=new JSONArray(); for(Dish d:data) array.put(d.json()); String text=new JSONObject().put("version",1).put("dishes",array).toString(); if(text.length()>4_000_000) throw new IllegalStateException("Memory storage is full. Existing memories are preserved."); if(!prefs.edit().putString("data",text).commit()) throw new IllegalStateException("Could not save food memories."); }
        catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("LocalFoodRepository","catch_3",e); throw new IllegalStateException(e); }
    }
    public static void validate(Dish d) {
        UUID.fromString(d.id); if(d.name.isBlank()||d.restaurant.isBlank()||d.name.length()>160||d.restaurant.length()>160||d.outlet.length()>160||d.notes.length()>2000) throw new IllegalArgumentException("Add a dish and restaurant; keep names under 160 characters and notes under 2,000.");
        if(d.rating< -1||d.rating>1) throw new IllegalArgumentException("Choose a valid rating.");
        for(Set<String> tags:List.of(d.satisfied,d.disliked,d.suggested)) if(!TasteMatcher.TAGS.containsAll(tags)) throw new IllegalArgumentException("Unknown taste tag.");
        if(!Collections.disjoint(d.satisfied,d.disliked)) throw new IllegalArgumentException("A taste cannot be both satisfied and disliked in the same feedback.");
        OrderingLinks.validate(d.swiggy,"swiggy"); OrderingLinks.validate(d.zomato,"zomato");
    }
}
