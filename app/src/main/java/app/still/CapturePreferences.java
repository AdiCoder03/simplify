package app.still;

import android.content.*;
import app.still.auth.ChatGptAccount;

/** One routing policy shared by the home screen and widget. */
public final class CapturePreferences {
    public static final String VOICE="app.still.CAPTURE_VOICE";
    public static boolean useAgent(boolean connected,boolean manual) { return connected&&!manual; }
    public static boolean connected(Context context) {
        try { return ChatGptAccount.get(context).connected(); } catch(IllegalStateException e) {app.simplify.diagnostics.FailureLog.capture("CapturePreferences","catch_1",e); return false; }
    }
    public static boolean manual(Context context) { return context.getSharedPreferences("settings",0).getBoolean("manual_capture",false); }
    public static boolean canUseAgent(Context context) { return connected(context)||CompanionApps.available(context); }
    public static void manual(Context context,boolean value) { context.getSharedPreferences("settings",0).edit().putBoolean("manual_capture",value).apply(); }
    public static Intent voiceIntent(Context context,boolean connected) {
        return new Intent(context,connected?AssistantActivity.class:MainActivity.class).setAction(VOICE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }
    public static void settings(Context context) { context.startActivity(new Intent(context,AssistantActivity.class).putExtra("show_settings",true)); }
}
