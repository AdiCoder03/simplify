package app.still.search;
import android.Manifest;import android.content.*;import android.content.pm.PackageManager;import android.location.*;import android.os.*;import java.util.*;import java.util.concurrent.*;
/** On-demand coarse fix; coordinates are neither persisted nor sent to the search model. */
public final class CurrentCity {
 public static final class PermissionRequired extends Exception{}
 public static String read(Context c)throws Exception{
  if(c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)throw new PermissionRequired();
  LocationManager manager=c.getSystemService(LocationManager.class);CompletableFuture<Location> fix=new CompletableFuture<>();CancellationSignal cancel=new CancellationSignal();String provider=null;
  for(String name:List.of(LocationManager.NETWORK_PROVIDER,LocationManager.FUSED_PROVIDER))if(manager.getAllProviders().contains(name)&&manager.isProviderEnabled(name)){provider=name;break;}
  if(provider==null)throw new IllegalStateException("Current location is unavailable. Turn on location or include a city in your search.");
  try{manager.getCurrentLocation(provider,cancel,Runnable::run,fix::complete);Location point=fix.get(12,TimeUnit.SECONDS);if(point==null||!fresh(point,SystemClock.elapsedRealtimeNanos()))throw new IllegalStateException("No fresh approximate location was available. Include a city in the search.");
   if(!Geocoder.isPresent())throw new IllegalStateException("This phone cannot resolve a city right now. Include a city in your search.");
   Geocoder geo=new Geocoder(c,Locale.getDefault());List<Address> addresses;
   if(Build.VERSION.SDK_INT>=33){CompletableFuture<List<Address>> result=new CompletableFuture<>();geo.getFromLocation(point.getLatitude(),point.getLongitude(),1,new Geocoder.GeocodeListener(){public void onGeocode(List<Address> list){result.complete(list);}public void onError(String ignored){result.completeExceptionally(new IllegalStateException("City lookup unavailable"));}});addresses=result.get(12,TimeUnit.SECONDS);}else addresses=geo.getFromLocation(point.getLatitude(),point.getLongitude(),1);
   if(addresses==null||addresses.isEmpty())throw new IllegalStateException("Could not identify your current city. Include a city in the search.");Address a=addresses.get(0);String city=a.getLocality();if(city==null||city.isBlank())city=a.getSubAdminArea();if(city==null||city.isBlank())throw new IllegalStateException("Could not identify your current city. Include a city in the search.");if(c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)throw new PermissionRequired();return city+(a.getAdminArea()==null?"":", "+a.getAdminArea())+(a.getCountryName()==null?"":", "+a.getCountryName());
  }catch(TimeoutException|ExecutionException failure){app.simplify.diagnostics.FailureLog.capture("search","current_city",failure);throw new IllegalStateException("Could not resolve your current city in time. Include a city in the search, or try again.",failure);}catch(SecurityException revoked){app.simplify.diagnostics.FailureLog.capture("search","location_revoked",revoked);throw new PermissionRequired();}finally{cancel.cancel();}
 }
 public static boolean fresh(Location p,long now){long age=now-p.getElapsedRealtimeNanos();return age>=0&&age<=120_000_000_000L&&p.hasAccuracy()&&p.getAccuracy()<=50000;}
 private CurrentCity(){}
}
