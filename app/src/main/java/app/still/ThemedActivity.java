package app.still;

import android.app.Activity;
import android.os.Bundle;

/** Apply platform dialog/control styles before inflation and refresh when returning from Appearance. */
public abstract class ThemedActivity extends Activity {
    private String appearance;
    @Override public void onCreate(Bundle state) { appearance=Themes.signature(this); setTheme(Themes.style(Themes.current(this))); super.onCreate(state); }
    @Override protected void onResume() { super.onResume(); if(!Themes.signature(this).equals(appearance)) recreate(); }
}
