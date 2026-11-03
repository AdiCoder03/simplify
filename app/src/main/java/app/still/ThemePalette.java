package app.still;

/** Immutable semantic colors: screen code never stores or mutates a global palette. */
final class ThemePalette {
    final String id,name,description;
    final int background,card,ink,muted,accent,accentText,tint,line,heroStart,heroEnd,heroText,heroMuted,onAccent,warning,onWarning;
    final boolean dark;
    ThemePalette(String id,String name,String description,int background,int card,int ink,int muted,int accent,int tint,int heroStart,int heroEnd) {
        this.id=id; this.name=name; this.description=description; this.background=background; this.card=card; this.ink=ink; this.muted=Themes.accessibleAccent(muted,background,card); this.accent=accent; this.tint=tint; this.heroStart=heroStart; this.heroEnd=heroEnd;
        dark=Themes.readable(background)==android.graphics.Color.WHITE; onAccent=Themes.readable(accent); heroText=Themes.readable(heroStart); heroMuted=heroText;
        accentText=Themes.accessibleAccent(accent,background,card,tint); line=Themes.blend(card,ink,0.15f);
        warning=dark?0xff423323:0xffF5E9D8; onWarning=dark?0xffFFDAA2:0xff80501E;
    }
}
