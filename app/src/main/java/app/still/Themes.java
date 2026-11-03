package app.still;

import android.content.*;
import android.graphics.Color;
import java.util.*;

/** Persistent theme selection plus pure palette/contrast rules shared by app and widget. */
final class Themes {
    private static final class Cached { final String key; final ThemePalette palette; Cached(String key,ThemePalette palette) { this.key=key; this.palette=palette; } }
    private static volatile Cached cached;
    static final List<ThemePalette> PRESETS=List.of(
        new ThemePalette("calm","Calm","Soft sage · quiet and familiar",0xffF5F6F2,Color.WHITE,0xff203B34,0xff64766D,0xff276451,0xffE4EDE3,0xff244E41,0xff183C32),
        new ThemePalette("harry_potter","Harry Potter","Midnight, parchment and gold · a little magic",0xff141B2B,0xff202A3B,0xffF7EED8,0xffBFC8D6,0xffE4BD6B,0xff34313A,0xff56313F,0xff25223C),
        new ThemePalette("mountain","Mountain","Glacier blue · pine shadows · open air",0xffEEF4F6,0xffFBFDFE,0xff203B48,0xff566D78,0xff24596E,0xffDDE9ED,0xff294F63,0xff142E3C),
        new ThemePalette("beach","Beach","Warm sand · sea glass · a slower tide",0xffFFF7E9,0xffFFFCF5,0xff254846,0xff5A7068,0xff006C70,0xffDEEEE7,0xff087278,0xff064B5A)
    );
    static android.content.SharedPreferences prefs(Context context) { return context.getSharedPreferences("appearance",0); }
    static ThemePalette current(Context context) {
        var preferences=prefs(context); String id=preferences.getString("theme","calm"),background=preferences.getString("background","#F5F6F2"),accent=preferences.getString("accent","#276451"),key=id+"|"+background+"|"+accent;
        Cached snapshot=cached; if(snapshot!=null&&snapshot.key.equals(key)) return snapshot.palette;
        ThemePalette selected=palette(id,background,accent); cached=new Cached(key,selected); return selected;
    }
    static ThemePalette palette(String id,String background,String accent) {
        for(ThemePalette theme:PRESETS) if(theme.id.equals(id)) return theme;
        if(!"custom".equals(id)) return PRESETS.get(0);
        try {
            int bg=parse(background),color=parse(accent),ink=readable(bg),card=blend(bg,Color.WHITE,ink==Color.WHITE?0.08f:0.60f);
            return new ThemePalette("custom","Your colours","A palette that feels like you",bg,card,ink,blend(bg,ink,0.76f),color,blend(bg,color,0.12f),color,blend(color,readable(color)==Color.WHITE?Color.BLACK:Color.WHITE,0.14f));
        } catch(IllegalArgumentException e) { return PRESETS.get(0); }
    }
    static int parse(String value) { if(value==null||!value.matches("#[a-fA-F0-9]{6}")) throw new IllegalArgumentException("Use a colour like #276451 (six hexadecimal digits)."); return Color.parseColor(value); }
    static void select(Context context,String id) {
        if(!id.equals("custom")&&PRESETS.stream().noneMatch(t->t.id.equals(id))) throw new IllegalArgumentException("Unknown theme");
        if(!prefs(context).edit().putString("theme",id).commit()) throw new IllegalStateException("Could not save theme."); VoiceWidget.refresh(context);
    }
    static void custom(Context context,String background,String accent) {
        parse(background); parse(accent);
        if(!prefs(context).edit().putString("theme","custom").putString("background",background.toUpperCase(Locale.ROOT)).putString("accent",accent.toUpperCase(Locale.ROOT)).commit()) throw new IllegalStateException("Could not save colours."); VoiceWidget.refresh(context);
    }
    static String signature(Context context) { var p=prefs(context); return p.getString("theme","calm")+p.getString("background","")+p.getString("accent",""); }
    static int style(ThemePalette p) {
        switch(p.id) { case "harry_potter": return R.style.AppTheme_HarryPotter; case "mountain": return R.style.AppTheme_Mountain; case "beach": return R.style.AppTheme_Beach; default: return p.dark?R.style.AppTheme_Dark:R.style.AppTheme; }
    }
    static int blend(int a,int b,float amount) { return Color.rgb(Math.round(Color.red(a)*(1-amount)+Color.red(b)*amount),Math.round(Color.green(a)*(1-amount)+Color.green(b)*amount),Math.round(Color.blue(a)*(1-amount)+Color.blue(b)*amount)); }
    private static double channel(int n) { double s=n/255.0; return s<=0.04045?s/12.92:Math.pow((s+0.055)/1.055,2.4); }
    static double luminance(int c) { return 0.2126*channel(Color.red(c))+0.7152*channel(Color.green(c))+0.0722*channel(Color.blue(c)); }
    static double contrast(int a,int b) { double x=luminance(a),y=luminance(b); return (Math.max(x,y)+0.05)/(Math.min(x,y)+0.05); }
    static int readable(int background) { return contrast(Color.WHITE,background)>=contrast(Color.BLACK,background)?Color.WHITE:Color.BLACK; }
    static int accessibleAccent(int color,int... surfaces) {
        int end=readable(surfaces[0]);
        for(int i=0;i<=100;i++) { int candidate=blend(color,end,i/100f); boolean pass=true; for(int bg:surfaces) pass&=contrast(candidate,bg)>=4.5; if(pass) return candidate; }
        return end;
    }
}
