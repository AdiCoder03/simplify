package app.simplify.savour;

import java.util.*;
import java.util.regex.*;

/** Explainable local retrieval. Suggested taste tags are weaker than the user's experience. */
public final class TasteMatcher {
    public static final List<String> TAGS=List.of("spicy","tangy","creamy","crunchy","smoky","sweet","savoury","rich","light","filling","fresh","warm","cold","cheesy","greasy","comforting");
    private static final Set<String> FOOD_WORDS=Set.of("pasta","pizza","burger","biryani","paneer","noodles","rice","sandwich","momo","momos","salad","cake","brownie","dal","dosa","idli","chicken","mutton","fish","prawn","prawns","coffee","soup","fries");
    private static final Map<String,String> WORDS=new LinkedHashMap<>();
    static {
        for(String tag:TAGS) WORDS.put(tag,tag);
        WORDS.put("crispy","crunchy"); WORDS.put("crisp","crunchy"); WORDS.put("crunch","crunchy"); WORDS.put("chilli","spicy"); WORDS.put("chili","spicy"); WORDS.put("fiery","spicy"); WORDS.put("sour","tangy"); WORDS.put("tart","tangy"); WORDS.put("buttery","creamy"); WORDS.put("bbq","smoky"); WORDS.put("savory","savoury"); WORDS.put("umami","savoury"); WORDS.put("indulgent","rich"); WORDS.put("heavy","rich"); WORDS.put("refreshing","fresh"); WORDS.put("hot","warm"); WORDS.put("chilled","cold"); WORDS.put("cheese","cheesy"); WORDS.put("oily","greasy"); WORDS.put("comfort","comforting");
    }
    public static final class Query {
        public final Set<String> want=new LinkedHashSet<>(),avoid=new LinkedHashSet<>(),foods=new LinkedHashSet<>(),avoidFoods=new LinkedHashSet<>(); public final String raw;
        public Query(String text) {
            raw=text.toLowerCase(Locale.ROOT); Matcher words=Pattern.compile("[a-z]+").matcher(raw);
            while(words.find()) { String word=words.group(),tag=WORDS.get(word); String prefix=raw.substring(Math.max(0,words.start()-28),words.start()); boolean negative=prefix.matches("(?s).*\\b(?:not|no|without|avoid)(?:\\s+too)?\\s+"); if(FOOD_WORDS.contains(word)) { if(negative) avoidFoods.add(word); else foods.add(word); } if(tag==null) continue; if(negative) avoid.add(tag); else want.add(tag); }
            want.removeAll(avoid);
        }
    }
    public static final class Match {
        public final Dish dish; public final int score; public final String reason;
        Match(Dish dish,int score,String reason) { this.dish=dish; this.score=score; this.reason=reason; }
    }
    public static List<Match> find(List<Dish> dishes,String text,String place,boolean likedOnly) {
        Query query=new Query(text); List<Match> matches=new ArrayList<>();
        Set<String> namedPlaces=new HashSet<>(),namedOutlets=new HashSet<>(); for(Dish d:dishes) { String name=d.restaurant.toLowerCase(Locale.ROOT); if(!name.isBlank()&&(query.raw.equals(name)||Pattern.compile("\\b(?:from|at)\\s+"+Pattern.quote(name)+"\\b").matcher(query.raw).find())) { namedPlaces.add(name); if(!d.outlet.isBlank()&&Pattern.compile("\\b"+Pattern.quote(d.outlet.toLowerCase(Locale.ROOT))+"\\b").matcher(query.raw).find()) namedOutlets.add(d.place()); } }
        for(Dish d:dishes) {
            if(likedOnly&&d.rating!=1||!place.isEmpty()&&!d.place().equals(place)||!namedPlaces.isEmpty()&&!namedPlaces.contains(d.restaurant.toLowerCase(Locale.ROOT))) continue;
            if(!namedOutlets.isEmpty()&&!namedOutlets.contains(d.place())) continue;
            String dishName=d.name.toLowerCase(Locale.ROOT);
            if(query.avoidFoods.stream().anyMatch(dishName::contains)) continue;
            if(!query.foods.isEmpty()&&(query.raw.contains(" or ")?query.foods.stream().noneMatch(dishName::contains):!query.foods.stream().allMatch(dishName::contains))) continue;
            Set<String> evidence=new HashSet<>(d.satisfied); evidence.addAll(d.suggested); evidence.addAll(d.disliked); if(!Collections.disjoint(evidence,query.avoid)) continue;
            int score=d.rating*3,hits=0; List<String> reasons=new ArrayList<>();
            for(String tag:query.want) {
                if(d.satisfied.contains(tag)) { score+=8; hits++; reasons.add(tag+" · you confirmed"); }
                else if(d.suggested.contains(tag)) { score+=2; hits++; reasons.add(tag+" · suggested, not confirmed"); }
                if(d.disliked.contains(tag)) { score-=10; reasons.add("you disliked its "+tag+" aspect"); }
            }
            if(!query.want.isEmpty()&&hits==0) continue;
            if(query.want.isEmpty()&&query.avoid.isEmpty()&&!query.raw.isBlank()&&namedPlaces.isEmpty()) {
                String hay=(d.name+" "+d.place()+" "+d.notes).toLowerCase(Locale.ROOT);
                List<String> terms=new ArrayList<>(); for(String token:query.raw.replaceAll("[^a-z0-9 ]"," ").split("\\s+")) if(token.length()>2&&!Set.of("open","savour","food","app","show","find","memories","memory","dishes","dish","liked","like","past","from","something","want","please","review","the","and","have","what","order","my","eat","hungry","craving","favourite","favourites","favorite","favorites","again","remember","restaurant","restaurants","place","places","some").contains(token)) terms.add(token);
                if(!terms.isEmpty()&&terms.stream().noneMatch(hay::contains)) continue;
            }
            if(reasons.isEmpty()) reasons.add(d.rating==1?"You liked this at "+d.place():d.rating<0?"Previously disliked":"Unrated memory");
            if(!query.avoid.isEmpty()) reasons.add("no saved evidence of "+String.join(", ",query.avoid)+"; check if important");
            matches.add(new Match(d,score,String.join(" · ",reasons)));
        }
        matches.sort(Comparator.comparingInt((Match m)->m.score).reversed().thenComparing(Comparator.comparingLong((Match m)->m.dish.updated).reversed())); return matches;
    }
    public static Set<String> suggest(String name) {
        Set<String> tags=new LinkedHashSet<>(); String s=name.toLowerCase(Locale.ROOT);
        if(s.matches(".*(crispy|fried|pakora|fries|chips).*")) tags.add("crunchy");
        if(s.matches(".*(cream|butter|alfredo|malai).*")) tags.add("creamy");
        if(s.matches(".*(tandoor|barbecue|bbq|smoked).*")) tags.add("smoky");
        if(s.matches(".*(chilli|chili|spicy|schezwan).*")) tags.add("spicy");
        if(s.matches(".*(cake|ice cream|brownie|gulab|dessert).*")) tags.add("sweet");
        if(s.matches(".*(cheese|pizza).*")) tags.add("cheesy");
        return tags;
    }
}
