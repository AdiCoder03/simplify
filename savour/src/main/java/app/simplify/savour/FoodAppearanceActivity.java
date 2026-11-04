package app.simplify.savour;
import android.os.Bundle;
import android.widget.*;
import android.view.*;
import app.simplify.design.AppAppearance;
/** The same paired palette registry as Simplify; local independent selection. */
public final class FoodAppearanceActivity extends FoodThemedActivity {
 @Override public void onCreate(Bundle state) { super.onCreate(state);var palette=FoodUi.colors(this);LinearLayout root=FoodUi.column(this);int p=FoodUi.dp(this,22);root.setPadding(p,p,p,p);root.setBackgroundColor(palette.background);ScrollView scroll=new ScrollView(this);scroll.addView(root);setContentView(scroll);FoodUi.bars(this);scroll.setOnApplyWindowInsetsListener((v,i)->{var bars=i.getInsets(WindowInsets.Type.systemBars());root.setPadding(p,p+bars.top,p,p+bars.bottom);return i;});
  root.addView(FoodUi.button(this,"‹  Back to Savour",this::finish,false));root.addView(FoodUi.title(this,"Set the mood.",28,palette.ink));
  Switch dark=new Switch(this);dark.setText("Dark mode");dark.setChecked(AppAppearance.dark(this));dark.setMinHeight(FoodUi.dp(this,48));dark.setOnCheckedChangeListener((v,on)->{AppAppearance.mode(this,on);recreate();});root.addView(dark);
  root.addView(FoodUi.text(this,"Each theme has its own light and dark palette. Custom colours are saved separately for each mode.",14,palette.muted));
  for(String id:AppAppearance.IDS) { var theme=AppAppearance.palette(id,AppAppearance.dark(this),"","");LinearLayout card=FoodUi.card(this,root);card.setBackground(FoodUi.shape(theme.card,FoodUi.dp(this,20)));card.addView(FoodUi.title(this,theme.name+(theme.id.equals(palette.id)?"  ✓":""),22,theme.ink));card.addView(FoodUi.text(this,theme.description,13,theme.muted));View stripe=new View(this);stripe.setBackgroundColor(theme.accent);card.addView(stripe,new LinearLayout.LayoutParams(-1,FoodUi.dp(this,4)));card.setContentDescription(theme.name+" theme");card.setFocusable(true);card.setOnClickListener(v->{AppAppearance.select(this,id);recreate();}); }
  LinearLayout custom=FoodUi.card(this,root);custom.addView(FoodUi.title(this,"Your colours · "+(AppAppearance.dark(this)?"dark":"light"),20,palette.ink));EditText bg=FoodUi.field(this,custom,"Background colour",AppAppearance.background(this,AppAppearance.dark(this)),false),accent=FoodUi.field(this,custom,"Accent colour",AppAppearance.accent(this,AppAppearance.dark(this)),false);custom.addView(FoodUi.button(this,"Apply my colours",()->{try{AppAppearance.custom(this,AppAppearance.dark(this),bg.getText().toString().trim(),accent.getText().toString().trim());recreate();}catch(Exception e){app.simplify.diagnostics.FailureLog.capture("FoodAppearanceActivity","catch_1",e);Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}},true));
 }
}
