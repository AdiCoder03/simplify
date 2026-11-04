package app.still.domains;
import android.content.*;import android.content.pm.PackageManager;import org.json.*;import java.util.*;import app.still.CompanionData;import app.simplify.fitness.FitnessData;import app.simplify.learning.LearningData;
/** Local engines when no legacy owner exists. Existing companion stores retain ownership until migration. */
public final class DomainStore {
 public static boolean installed(Context c,String pkg){try{c.getPackageManager().getPackageInfo(pkg,0);return true;}catch(PackageManager.NameNotFoundException absent){/* diagnostics:expected uninstalled legacy store */return false;}}
 public static boolean localOwner(Context c,String pkg){return Set.of(CompanionData.FITNESS,"app.simplify.grove").contains(pkg)&&c.getSharedPreferences("domain_store_routes",0).getBoolean(pkg,false);}
 public static boolean available(Context c,String pkg){return localOwner(c,pkg)||(Set.of(CompanionData.FITNESS,"app.simplify.grove").contains(pkg)&&!installed(c,pkg))||CompanionData.available(c,pkg);}
 public static JSONObject call(Context c,String pkg,String id,String command,JSONObject payload)throws Exception{
  UUID.fromString(id);if(!Set.of(CompanionData.FOOD,CompanionData.FITNESS,"app.simplify.grove").contains(pkg))throw new IllegalArgumentException("Unknown domain store");
  if(pkg.equals(CompanionData.FOOD)||!localOwner(c,pkg)&&installed(c,pkg))return CompanionData.call(c,pkg,id,command,payload);
  if(!c.getSharedPreferences("domain_store_routes",0).edit().putBoolean(pkg,true).commit())throw new IllegalStateException("Could not preserve the local records location. No record was changed.");
  return pkg.equals(CompanionData.FITNESS)?new FitnessData(c).execute(id,command,payload):new LearningData(c).execute(id,command,payload);
 }
 private DomainStore(){}
}
