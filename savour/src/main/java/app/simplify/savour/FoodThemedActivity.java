package app.simplify.savour;
import android.app.Activity;
import android.os.Bundle;
import app.simplify.design.AppAppearance;
public abstract class FoodThemedActivity extends Activity {
 private String appearance;
 @Override public void onCreate(Bundle state) { appearance=AppAppearance.signature(this);setTheme(style(AppAppearance.current(this,"ember")));super.onCreate(state); }
 static int style(AppAppearance.Palette p) { if(p.dark)return switch(p.id){case "calm"->R.style.FoodTheme_CalmDark;case "harry_potter"->R.style.FoodTheme_HarryDark;case "mountain"->R.style.FoodTheme_MountainDark;case "beach"->R.style.FoodTheme_BeachDark;default->R.style.FoodTheme_Dark;};return switch(p.id){case "calm"->R.style.FoodTheme_CalmLight;case "harry_potter"->R.style.FoodTheme_HarryLight;case "mountain"->R.style.FoodTheme_MountainLight;case "beach"->R.style.FoodTheme_BeachLight;default->R.style.FoodTheme;}; }
 @Override protected void onResume() { super.onResume();if(!appearance.equals(AppAppearance.signature(this)))recreate(); }
}
