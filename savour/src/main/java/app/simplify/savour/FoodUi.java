package app.simplify.savour;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

final class FoodUi {
    static app.simplify.design.AppAppearance.Palette colors(Activity a) { return app.simplify.design.AppAppearance.current(a,"ember"); }
    static int dp(Activity a,int n) { return Math.round(n*a.getResources().getDisplayMetrics().density); }
    static GradientDrawable shape(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d; }
    static LinearLayout column(Activity a) { LinearLayout l=new LinearLayout(a); l.setOrientation(1); return l; }
    static TextView text(Activity a,String text,int size,int color) { TextView v=new TextView(a); v.setText(text); v.setTextSize(size); v.setTextColor(color); v.setIncludeFontPadding(false); v.setLineSpacing(dp(a,3),1); v.setPadding(0,dp(a,5),0,dp(a,5)); return v; }
    static TextView title(Activity a,String text,int size,int color) { TextView v=text(a,text,size,color); v.setTypeface(Typeface.create("sans-serif-medium",0)); return v; }
    static Button button(Activity a,String text,Runnable action,boolean primary) { Button b=new Button(a); b.setText(text); b.setTextSize(14); b.setAllCaps(false); b.setTextColor(primary?colors(a).onAccent:colors(a).accentText); b.setMinHeight(dp(a,50)); b.setMinimumHeight(dp(a,50)); b.setPadding(dp(a,12),dp(a,8),dp(a,12),dp(a,8)); b.setStateListAnimator(null); b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22994A37),shape(primary?colors(a).accent:colors(a).tint,dp(a,18)),null)); b.setOnClickListener(v->action.run()); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(a,5),0,dp(a,5)); b.setLayoutParams(lp); return b; }
    static LinearLayout card(Activity a,LinearLayout parent) { LinearLayout card=column(a); int p=dp(a,18); card.setPadding(p,p,p,p); GradientDrawable bg=shape(colors(a).card,dp(a,22)); bg.setStroke(dp(a,1),colors(a).line); card.setBackground(bg); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(a,6),0,dp(a,6)); parent.addView(card,lp); return card; }
    static EditText field(Activity a,LinearLayout parent,String label,String value,boolean multiline) { parent.addView(title(a,label,13,colors(a).ink)); EditText field=new EditText(a); field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(multiline||label.contains("link")?2000:160)}); field.setText(value); field.setHint(label.contains("link")?"https://…":multiline?"What did you enjoy? What would you change?":label.equals("Dish")?"e.g. Crispy paneer tikka":label.equals("Restaurant")?"Restaurant name":"Neighbourhood or branch"); field.setTextColor(colors(a).ink); field.setHintTextColor(colors(a).muted); field.setTextSize(15); field.setSingleLine(!multiline); field.setMinLines(multiline?2:1); field.setMaxLines(multiline?4:1); field.setContentDescription(label); field.setPadding(dp(a,12),dp(a,12),dp(a,12),dp(a,12)); GradientDrawable fieldBackground=shape(colors(a).card,dp(a,12)); fieldBackground.setStroke(dp(a,1),colors(a).line); field.setBackground(fieldBackground); parent.addView(field); return field; }
    static void bars(Activity a) { a.getWindow().setBackgroundDrawable(new ColorDrawable(colors(a).background)); a.getWindow().setStatusBarColor(colors(a).background); a.getWindow().setNavigationBarColor(colors(a).background); int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS; a.getWindow().getDecorView().getWindowInsetsController().setSystemBarsAppearance(colors(a).dark?0:mask,mask); }
}
