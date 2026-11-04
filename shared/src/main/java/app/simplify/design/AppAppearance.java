package app.simplify.design;

import android.content.Context;
import android.graphics.Color;
import java.util.*;

/** Shared by independent APKs. Each app owns its preferences; no cross-app state or mutable global colours. */
public final class AppAppearance {
 public static final List<String> IDS=List.of("calm","harry_potter","mountain","beach","ember");
 public static final class Palette {
  public final String id,name,description; public final int background,card,ink,muted,accent,tint,heroStart,heroEnd,onAccent,accentText,line,heroText; public final boolean dark;
  Palette(String id,String name,String description,int background,int card,int ink,int muted,int accent,int tint,int heroStart,int heroEnd) {
   this.id=id;this.name=name;this.description=description;this.background=background;this.card=card;this.ink=ink;this.muted=accessibleAccent(muted,background,card);this.accent=accent;this.tint=tint;this.heroStart=heroStart;this.heroEnd=heroEnd;dark=readable(background)==Color.WHITE;onAccent=readable(accent);accentText=accessibleAccent(accent,background,card,tint);line=blend(card,ink,.15f);heroText=readable(heroStart);
  }
 }
 public static android.content.SharedPreferences prefs(Context c) { return c.getSharedPreferences("appearance",0); }
 public static boolean dark(Context c) { return !prefs(c).getString("mode","dark").equals("light"); }
 public static String signature(Context c) { return new TreeMap<>(prefs(c).getAll()).toString(); }
 public static Palette current(Context c,String fallback) { var p=prefs(c);boolean dark=dark(c);return palette(p.getString("theme",fallback),dark,background(c,dark),accent(c,dark)); }
 public static String background(Context c,boolean dark) { var p=prefs(c);return p.getString(dark?"background_dark":"background_light",dark?"#14241F":p.getString("background","#F5F6F2")); }
 public static String accent(Context c,boolean dark) { var p=prefs(c);return p.getString(dark?"accent_dark":"accent_light",dark?"#A3CDB6":p.getString("accent","#276451")); }
 public static void mode(Context c,boolean dark) { save(prefs(c).edit().putString("mode",dark?"dark":"light")); }
 public static void select(Context c,String id) { if(!IDS.contains(id)&&!id.equals("custom"))throw new IllegalArgumentException("Unknown theme");save(prefs(c).edit().putString("theme",id)); }
 public static void custom(Context c,boolean dark,String bg,String accent) { parse(bg);parse(accent);save(prefs(c).edit().putString("theme","custom").putString(dark?"background_dark":"background_light",bg.toUpperCase(Locale.ROOT)).putString(dark?"accent_dark":"accent_light",accent.toUpperCase(Locale.ROOT))); }
 private static void save(android.content.SharedPreferences.Editor e) { if(!e.commit())throw new IllegalStateException("Could not save appearance."); }
 public static Palette palette(String id,boolean dark,String bg,String color) {
  if(id.equals("custom")) { try { int b=parse(bg),a=parse(color),ink=readable(b),card=blend(b,Color.WHITE,ink==Color.WHITE?.07f:.6f);return new Palette(id,"Your colours","A canvas of your own",b,card,ink,blend(b,ink,.76f),a,blend(b,a,.12f),a,blend(a,readable(a)==Color.WHITE?Color.BLACK:Color.WHITE,.14f)); }catch(IllegalArgumentException ignored){app.simplify.diagnostics.FailureLog.capture("AppAppearance","catch_1",ignored);id="calm";} }
  switch(id) {
   case "harry_potter": return dark?new Palette(id,"Harry Potter","Moonlit towers · antique gold",0xff141B2B,0xff202A3B,0xffF7EED8,0xffBFC8D6,0xffE4BD6B,0xff34313A,0xff56313F,0xff25223C):new Palette(id,"Harry Potter","Parchment · burgundy · warm sunlight",0xffF8F0DF,0xffFFFAEF,0xff382831,0xff776453,0xff75404C,0xffEBDCC5,0xffEEDBB3,0xffE5C899);
   case "mountain": return dark?new Palette(id,"Mountain","Alpine night · glacier blue",0xff101E29,0xff192C39,0xffE1EFF3,0xffB1C6D2,0xff9AC8DE,0xff233E4C,0xff203E52,0xff112735):new Palette(id,"Mountain","Glacier blue · pine shadows · open air",0xffEEF4F6,0xffFBFDFE,0xff203B48,0xff566D78,0xff24596E,0xffDDE9ED,0xffD7E5EB,0xffBCD3DD);
   case "beach": return dark?new Palette(id,"Beach","After the tide · luminous sea glass",0xff102527,0xff193539,0xffE3F2EC,0xffACCAC3,0xff8ED3C5,0xff234649,0xff1C4D52,0xff102F38):new Palette(id,"Beach","Warm sand · sea glass · a slower tide",0xffFFF7E9,0xffFFFCF5,0xff254846,0xff5A7068,0xff006C70,0xffDEEEE7,0xffDBEEE5,0xffBBDED5);
   case "ember": return dark?new Palette(id,"Ember","Cocoa · terracotta · candlelight",0xff241B19,0xff332621,0xffF7E9DE,0xffD2B9AC,0xffF1AE91,0xff4B342C,0xff543A2D,0xff34221C):new Palette(id,"Ember","Warm cream · toasted terracotta",0xffFFF8F0,0xffFFFCF7,0xff3D302B,0xff78635A,0xffA84835,0xffF6E6DB,0xffF4DDCC,0xffEAC7AF);
   default:return dark?new Palette("calm","Calm","Deep sage · a quieter evening",0xff12231E,0xff1D322A,0xffE6F0E8,0xffACC3B4,0xffA3CDB6,0xff2B4638,0xff234638,0xff132F25):new Palette("calm","Calm","Soft sage · quiet and familiar",0xffF5F6F2,Color.WHITE,0xff203B34,0xff64766D,0xff276451,0xffE4EDE3,0xffE0EBE2,0xffC9DFCF);
  }
 }
 public static int parse(String v) { if(v==null||!v.matches("#[a-fA-F0-9]{6}"))throw new IllegalArgumentException("Use a colour like #276451 (six hexadecimal digits).");return Color.parseColor(v); }
 public static int blend(int a,int b,float n) { return Color.rgb(Math.round(Color.red(a)*(1-n)+Color.red(b)*n),Math.round(Color.green(a)*(1-n)+Color.green(b)*n),Math.round(Color.blue(a)*(1-n)+Color.blue(b)*n)); }
 private static double channel(int n) { double s=n/255.;return s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4); }
 public static double luminance(int c) { return .2126*channel(Color.red(c))+.7152*channel(Color.green(c))+.0722*channel(Color.blue(c)); }
 public static double contrast(int a,int b) { double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05); }
 public static int readable(int bg) { return contrast(Color.WHITE,bg)>=contrast(Color.BLACK,bg)?Color.WHITE:Color.BLACK; }
 public static int accessibleAccent(int c,int... surfaces) { int end=readable(surfaces[0]);for(int i=0;i<=100;i++) { int candidate=blend(c,end,i/100f);boolean pass=true;for(int bg:surfaces)pass&=contrast(candidate,bg)>=4.5;if(pass)return candidate; }return end; }
 private AppAppearance() {}
}
