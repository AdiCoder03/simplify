package app.still.search;
import org.json.*;import java.time.*;import java.util.*;import java.util.regex.Pattern;
/** Search location policy is independent of GPS, models and storage. */
public final class SearchLocation {
 public static final class Choice{public final String place,source;public final boolean device;public final ZonedDateTime when;Choice(String p,String s,boolean d,ZonedDateTime w){place=p;source=s;device=d;when=w;}}
 public static Choice resolve(String source,JSONObject args,JSONObject facts,ZonedDateTime now)throws Exception{return resolve(source,args,facts,new JSONArray(),now);}
 public static Choice resolve(String source,JSONObject args,JSONObject facts,JSONArray plans,ZonedDateTime now)throws Exception{
  String place=args.getString("location").trim(),at=args.getString("at");if(place.length()>160)throw new IllegalArgumentException("Keep the search place under 160 characters");
  ZonedDateTime when=at.isBlank()?now:OffsetDateTime.parse(at).toZonedDateTime();
  if(!place.isEmpty()){if(!namedPlace(source,place))throw new IllegalArgumentException("Use the place explicitly named in your request");return new Choice(place,"place in your request",false,when);}
  if(!args.getBoolean("needs_location"))return new Choice("","global search",false,when);
  if(!at.isBlank()){String exact=LocationPlans.matching(plans,when.toInstant());if(!exact.isBlank())return new Choice(exact,"saved plan for this timestamp",false,when);
   Set<String> planned=new TreeSet<>();for(Iterator<String> keys=facts.keys();keys.hasNext();){JSONObject f=facts.optJSONObject(keys.next());if(f==null||!f.optString("kind").equals("planned_city"))continue;String from=f.optString("valid_from"),until=f.optString("valid_until");if(from.isBlank()||until.isBlank())continue;
    try{if(!when.toLocalDate().isBefore(LocalDate.parse(from))&&!when.toLocalDate().isAfter(LocalDate.parse(until))&&!f.optString("value").isBlank())planned.add(f.optString("value"));}catch(java.time.DateTimeException bad){app.simplify.diagnostics.FailureLog.capture("search","planned_date",bad);}}
   if(planned.size()>1)throw new IllegalStateException("Your travel notes give different locations for that date. Tell me which place to search.");if(planned.size()==1)return new Choice(planned.iterator().next(),"planned city for that date; exact arrival time is unknown",false,when);
   if(java.time.Duration.between(now.toInstant(),when.toInstant()).abs().toMinutes()>30)throw new IllegalStateException("I do not have your expected location for that date. Include a city in the search or tell me your dated travel plans.");
  }
  return new Choice("","current approximate device city",true,when);
 }
 public static boolean namedPlace(String source,String place){return Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])"+Pattern.quote(place)+"(?![\\p{L}\\p{N}])").matcher(source).find();}
 private SearchLocation(){}
}
