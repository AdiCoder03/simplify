package app.still;
import android.app.Instrumentation;import android.content.*;import org.json.*;import java.util.*;import app.still.domains.DomainStore;
/** Local fixture stores only. Existing legacy owners are read for compatibility, never rewritten here. */
final class DomainRepairChecks {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static List<String> run(Instrumentation r)throws Exception{
  Context real=r.getTargetContext();List<String> passed=new ArrayList<>();String prefix="verification_domains_"+UUID.randomUUID()+"_";
  Context fixture=new ContextWrapper(real){public android.content.SharedPreferences getSharedPreferences(String n,int mode){return real.getSharedPreferences(prefix+n,mode);}public Context getApplicationContext(){return this;}};
  try{
   for(String pkg:List.of(CompanionData.FITNESS,"app.simplify.grove")){
    if(DomainStore.installed(real,pkg))continue;
    boolean fitness=pkg.equals(CompanionData.FITNESS);String id=UUID.randomUUID().toString();JSONObject record=fitness?new JSONObject().put("id",id).put("activity","TEST walk").put("date",java.time.LocalDate.now().toString()).put("minutes",12).put("distance_km",0).put("notes",""):new JSONObject().put("id",id).put("title","TEST guitar").put("why","").put("target","").put("self_rating",0);
    JSONObject payload=new JSONObject().put("kind",fitness?"cardio":"skills").put("record",record);DomainStore.call(fixture,pkg,id,"put",payload);DomainStore.call(fixture,pkg,id,"put",payload);JSONObject data=DomainStore.call(fixture,pkg,UUID.randomUUID().toString(),"get",new JSONObject());check(data.getJSONArray(fitness?"cardio":"skills").length()==1,"Absent legacy domain uses one canonical local record on retry");check(DomainStore.available(real,pkg),"Local domain available without installing companion");check(DomainStore.localOwner(fixture,pkg),"Local ownership remains pinned for future companion installation");
    passed.add(fitness?"Fitness tracking works locally without a Stride companion and retries once":"Learning tracking works locally without a Grove companion and retries once");
   }
   check(CompanionData.available(real,CompanionData.FOOD),"Installed Savour must provide the matching data service");JSONObject food=CompanionData.call(real,CompanionData.FOOD,UUID.randomUUID().toString(),"get",new JSONObject());check(food.has("dishes"),"Existing food store readable through compatible service");passed.add("Installed Savour data service is compatible and existing food records are readable");
  }finally{for(String name:List.of("fitness_records","learning_records","domain_store_routes"))check(real.deleteSharedPreferences(prefix+name),"Fixture cleanup failed");}
  return passed;
 }
}
