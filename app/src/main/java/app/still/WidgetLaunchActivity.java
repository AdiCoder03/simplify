package app.still;

import android.app.Activity;
import android.os.Bundle;

/** Resolve the account on every tap rather than embedding account state in RemoteViews. */
public final class WidgetLaunchActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        startActivity(CapturePreferences.voiceIntent(this,CapturePreferences.canUseAgent(this)));
        finish();
    }
}
