package app.simplify.savour;

import org.json.*;
import java.util.*;

/** A dish belongs to a particular restaurant/outlet; feedback is never a global cuisine rating. */
public final class Dish {
    public String id=UUID.randomUUID().toString(),name="",restaurant="",outlet="",notes="",swiggy="",zomato="";
    public int rating=0; public long updated; public final Set<String> satisfied=new LinkedHashSet<>(),disliked=new LinkedHashSet<>(),suggested=new LinkedHashSet<>();
    public JSONArray history=new JSONArray();
    public String place() { return restaurant+(outlet.isBlank()?"":" · "+outlet); }
    public JSONObject json() {
        try { return new JSONObject().put("id",id).put("name",name).put("restaurant",restaurant).put("outlet",outlet).put("notes",notes).put("swiggy",swiggy).put("zomato",zomato).put("rating",rating).put("updated",updated).put("satisfied",new JSONArray(satisfied)).put("disliked",new JSONArray(disliked)).put("suggested",new JSONArray(suggested)).put("history",history); }
        catch(JSONException e) {app.simplify.diagnostics.FailureLog.capture("Dish","catch_1",e); throw new IllegalStateException(e); }
    }
    public static Dish from(JSONObject o) throws JSONException {
        Dish d=new Dish(); d.id=o.getString("id"); UUID.fromString(d.id); d.name=o.getString("name"); d.restaurant=o.getString("restaurant"); d.outlet=o.optString("outlet"); d.notes=o.optString("notes"); d.swiggy=o.optString("swiggy"); d.zomato=o.optString("zomato"); d.rating=o.optInt("rating",1); d.updated=o.optLong("updated");
        read(o.optJSONArray("satisfied"),d.satisfied); read(o.optJSONArray("disliked"),d.disliked); read(o.optJSONArray("suggested"),d.suggested); d.history=o.optJSONArray("history"); if(d.history==null) d.history=new JSONArray(); return d;
    }
    private static void read(JSONArray a,Set<String> out) throws JSONException { if(a!=null) for(int i=0;i<a.length();i++) out.add(a.getString(i)); }
}
