package app.still;
import android.content.*;
import java.util.*;
import app.simplify.design.AppAppearance;
/** Android styling/widget adapter over the common, paired palette registry. */
final class Themes {
 static ThemePalette wrap(AppAppearance.Palette p) { return new ThemePalette(p.id,p.name,p.description,p.background,p.card,p.ink,p.muted,p.accent,p.tint,p.heroStart,p.heroEnd); }
 static final List<ThemePalette> PRESETS=AppAppearance.IDS.stream().map(id->wrap(AppAppearance.palette(id,false,"", ""))).toList();
 static android.content.SharedPreferences prefs(Context c) { return AppAppearance.prefs(c); }
 private record Cache(String signature,ThemePalette palette) {} private static volatile Cache cache;
 static ThemePalette current(Context c) { String key=signature(c);Cache snapshot=cache;if(snapshot!=null&&snapshot.signature.equals(key))return snapshot.palette;ThemePalette palette=wrap(AppAppearance.current(c,"calm"));cache=new Cache(key,palette);return palette; }
 static ThemePalette variant(String id,boolean dark) { return wrap(AppAppearance.palette(id,dark,"#14241F","#A3CDB6")); }
 static ThemePalette palette(String id,String background,String accent) { return wrap(AppAppearance.palette(id,readableSafe(background),background,accent)); }
 private static boolean readableSafe(String background) { try { return readable(parse(background))==android.graphics.Color.WHITE; } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("Themes","catch_1",e); return false; } }
 static void select(Context c,String id) { AppAppearance.select(c,id);VoiceWidget.refresh(c); }
 static void custom(Context c,String bg,String accent) { AppAppearance.custom(c,AppAppearance.dark(c),bg,accent);VoiceWidget.refresh(c); }
 static void mode(Context c,boolean dark) { AppAppearance.mode(c,dark);VoiceWidget.refresh(c); }
 static String signature(Context c) { return AppAppearance.signature(c); }
 static int style(ThemePalette p) { if(p.dark) return switch(p.id){case "harry_potter"->R.style.AppTheme_HarryPotter;case "mountain"->R.style.AppTheme_MountainDark;case "beach"->R.style.AppTheme_BeachDark;case "ember"->R.style.AppTheme_EmberDark;default->R.style.AppTheme_Dark;}; return switch(p.id){case "harry_potter"->R.style.AppTheme_HarryPotterLight;case "mountain"->R.style.AppTheme_Mountain;case "beach"->R.style.AppTheme_Beach;case "ember"->R.style.AppTheme_EmberLight;default->R.style.AppTheme;}; }
 static int parse(String s) { return AppAppearance.parse(s); }
 static int blend(int a,int b,float n) { return AppAppearance.blend(a,b,n); }
 static double luminance(int c) { return AppAppearance.luminance(c); }
 static double contrast(int a,int b) { return AppAppearance.contrast(a,b); }
 static int readable(int bg) { return AppAppearance.readable(bg); }
 static int accessibleAccent(int c,int... surfaces) { return AppAppearance.accessibleAccent(c,surfaces); }
}
