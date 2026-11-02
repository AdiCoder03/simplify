package app.still;
import android.content.*;
public final class RestoreReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        // Re-register alarms only. Do not start a media foreground service from boot.
        AlarmEngine.restore(c);
    }
}
