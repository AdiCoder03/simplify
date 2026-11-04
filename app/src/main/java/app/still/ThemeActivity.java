package app.still;

import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** Theme previews and a deliberately small custom editor, all backed by semantic palettes. */
public final class ThemeActivity extends ThemedActivity {
    private EditText background,accent; private String editedAppearance;
    @Override public void onCreate(Bundle state) { super.onCreate(state); editedAppearance=Themes.signature(this); render(); if(state!=null&&editedAppearance.equals(state.getString("draft_appearance"))) { background.setText(state.getString("background",background.getText().toString())); accent.setText(state.getString("accent",accent.getText().toString())); } }
    @Override protected void onSaveInstanceState(Bundle state) { state.putString("draft_appearance",editedAppearance); state.putString("background",background.getText().toString()); state.putString("accent",accent.getText().toString()); super.onSaveInstanceState(state); }
    private void render() {
        ThemePalette current=Themes.current(this); LinearLayout root=Ui.screen(this);
        LinearLayout header=Ui.row(this); View back=Ui.icon(this,"close",current.ink,this::finish); back.setContentDescription("Back to settings"); header.addView(back); header.addView(Ui.title(this,"Make it yours",28,current.ink)); root.addView(header);
        root.addView(Ui.text(this,"A different place to leave your thoughts.\nYour theme follows you into the agent, alarms and widget.",15,current.muted)); root.addView(Ui.space(this,16));
        Switch night=new Switch(this); night.setText("Dark mode"); night.setMinHeight(Ui.dp(this,48)); night.setChecked(app.simplify.design.AppAppearance.dark(this)); night.setOnCheckedChangeListener((v,on)->{ Themes.mode(this,on); recreate(); }); root.addView(night);
        root.addView(Ui.text(this,"Every theme has a separate day and night palette. Your choice stays on this device.",14,current.muted));
        for(ThemePalette preset:Themes.PRESETS) { ThemePalette palette=Themes.variant(preset.id,app.simplify.design.AppAppearance.dark(this));
            FrameLayout card=new FrameLayout(this); GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{palette.heroStart,palette.heroEnd}); gradient.setCornerRadius(Ui.dp(this,24)); card.setBackground(gradient); card.setClipToOutline(true);
            card.addView(new ThemeArtwork(this,palette),new FrameLayout.LayoutParams(-1,-1));
            LinearLayout body=Ui.column(this); int p=Ui.dp(this,20); body.setPadding(p,p,p,p);
            TextView title=Ui.title(this,palette.name+(palette.id.equals(current.id)?"  ✓":""),22,palette.heroText); body.addView(title);
            if(palette.id.equals("harry_potter")) title.setTypeface(android.graphics.Typeface.create("serif",0));
            body.addView(Ui.text(this,palette.description,13,palette.heroMuted)); body.addView(Ui.space(this,12));
            LinearLayout swatches=Ui.row(this); for(int color:new int[]{palette.background,palette.card,palette.accent,palette.ink}) { View swatch=new View(this); swatch.setBackground(Ui.shape(color,Ui.dp(this,16))); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Ui.dp(this,22),Ui.dp(this,22)); lp.setMargins(0,0,Ui.dp(this,8),0); swatches.addView(swatch,lp); } body.addView(swatches);
            card.addView(body,new FrameLayout.LayoutParams(-1,-2)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,Ui.dp(this,6),0,Ui.dp(this,8)); root.addView(card,lp);
            card.setFocusable(true); card.setContentDescription(palette.name+" theme"+(palette.id.equals(current.id)?", selected":"")); card.setOnClickListener(v->{ try { Themes.select(this,palette.id); recreate(); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("ThemeActivity","catch_1",e); toast(e.getMessage()); } });
        }
        LinearLayout custom=Ui.card(this,root); custom.addView(Ui.title(this,"Your own colours"+(current.id.equals("custom")?"  ✓":""),22,current.ink)); custom.addView(Ui.text(this,"Choose the canvas and accent for this mode. Light and dark colours are saved separately. Text and buttons adjust to keep things readable.",14,current.muted));
        background=field(custom,"Background",app.simplify.design.AppAppearance.background(this,app.simplify.design.AppAppearance.dark(this)));
        swatches(custom,background,new String[]{"#F5F6F2","#FFFFFF","#141B2B","#172B25","#FFF7E9","#EEF4F6"});
        accent=field(custom,"Accent",app.simplify.design.AppAppearance.accent(this,app.simplify.design.AppAppearance.dark(this)));
        swatches(custom,accent,new String[]{"#276451","#E4BD6B","#24596E","#006C70","#89527B","#B74735"});
        custom.addView(Ui.button(this,"Apply my colours",()->{ try { Themes.custom(this,background.getText().toString().trim(),accent.getText().toString().trim()); recreate(); } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("ThemeActivity","catch_2",e); toast(e.getMessage()); } }));
        Ui.appear(root);
    }
    private EditText field(LinearLayout root,String name,String value) {
        root.addView(Ui.title(this,name,14,Themes.current(this).ink)); EditText field=new EditText(this); field.setSingleLine(); field.setText(value); field.setTextSize(16); field.setTextColor(Themes.current(this).ink); field.setContentDescription(name+" colour, hexadecimal"); field.setSelectAllOnFocus(true); field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS); field.setPadding(Ui.dp(this,14),Ui.dp(this,12),Ui.dp(this,14),Ui.dp(this,12)); field.setBackground(Ui.surface(this,Themes.current(this).background,12,true)); root.addView(field); return field;
    }
    private void swatches(LinearLayout root,EditText target,String[] colors) {
        LinearLayout row=Ui.row(this);
        for(String value:colors) { FrameLayout touch=new FrameLayout(this); View dot=new View(this); GradientDrawable shape=Ui.shape(Color.parseColor(value),Ui.dp(this,16)); shape.setStroke(Ui.dp(this,1),Themes.current(this).muted); dot.setBackground(shape); FrameLayout.LayoutParams size=new FrameLayout.LayoutParams(Ui.dp(this,24),Ui.dp(this,24),Gravity.CENTER); touch.addView(dot,size); touch.setContentDescription("Use "+value); touch.setFocusable(true); touch.setOnClickListener(v->target.setText(value)); row.addView(touch,new LinearLayout.LayoutParams(0,Ui.dp(this,48),1)); } root.addView(row);
    }
    private void toast(String text) { Toast.makeText(this,text,Toast.LENGTH_LONG).show(); }
}
