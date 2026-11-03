package app.still;

import android.app.Instrumentation;
import android.graphics.Color;
import android.widget.*;
import java.util.*;

final class ThemeChecks {
    private static void check(boolean condition,String label) { if(!condition) throw new AssertionError(label); }
    static String run(Instrumentation instrumentation) {
        var context=instrumentation.getTargetContext(); var prefs=Themes.prefs(context);
        Map<String,?> before=prefs.getAll();
        try {
            List<ThemePalette> palettes=new ArrayList<>(); for(ThemePalette preset:Themes.PRESETS) for(boolean dark:new boolean[]{false,true}) {ThemePalette variant=Themes.variant(preset.id,dark); palettes.add(variant); check(variant.dark==dark,"Paired theme brightness "+preset.id); check(Themes.variant(preset.id,false).background!=Themes.variant(preset.id,true).background,"Distinct light/dark palettes");}
            for(String background:new String[]{"#000000","#FFFFFF","#777777","#123456"}) for(String accent:new String[]{"#FFFFFF","#000000","#FFFF00","#FF00FF"}) palettes.add(Themes.palette("custom",background,accent));
            for(ThemePalette p:palettes) {
                check(Themes.contrast(p.onAccent,p.accent)>=4.5,"Primary text contrast: "+p.name);
                for(int surface:new int[]{p.background,p.card}) { check(Themes.contrast(p.ink,surface)>=4.5,"Body text contrast: "+p.name); check(Themes.contrast(p.muted,surface)>=4.5,"Muted text contrast: "+p.name); check(Themes.contrast(p.accentText,surface)>=4.5,"Accent contrast: "+p.name); }
                check(Themes.contrast(p.heroText,p.heroStart)>=4.5&&Themes.contrast(p.heroText,p.heroEnd)>=4.5,"Hero/widget contrast: "+p.name);
            }
            for(ThemePalette p:Themes.PRESETS) {
                Themes.select(context,p.id); ThemePalette selected=Themes.current(context); check(Themes.current(context).id.equals(p.id),"Selection persists");
                instrumentation.runOnMainSync(()->{ var view=VoiceWidget.views(context).apply(context,new FrameLayout(context)); TextView title=view.findViewById(R.id.widget_title); check(title.getCurrentTextColor()==selected.heroText,"Widget applies current theme"); });
            }
            Themes.mode(context,true); Themes.custom(context,"#123456","#ABCDEF"); check(Themes.current(context).id.equals("custom")&&Themes.current(context).accent==Color.parseColor("#ABCDEF"),"Custom colours persist exactly");
            Themes.mode(context,false); Themes.custom(context,"#FFFFFF","#276451"); Themes.mode(context,true); check(Themes.current(context).background==Color.parseColor("#123456"),"Independent custom dark palette");
            String signature=Themes.signature(context); boolean rejected=false; try { Themes.custom(context,"not-a-colour","#123456"); } catch(IllegalArgumentException e) { rejected=true; }
            check(rejected&&Themes.signature(context).equals(signature),"Invalid edit preserves prior theme");
            check(Themes.palette("unknown","","").id.equals("calm"),"Unknown themes fall back safely");
        } finally {
            var editor=prefs.edit().clear(); for(var entry:before.entrySet()) editor.putString(entry.getKey(),(String)entry.getValue()); editor.commit(); VoiceWidget.refresh(context);
        }
        return "Paired light/dark contrast, independent custom palettes, widget tint and invalid-input preservation";
    }
}
