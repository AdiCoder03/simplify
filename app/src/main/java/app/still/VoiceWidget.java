package app.still;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.widget.RemoteViews;

/** A tap opens foreground speech capture; this receiver never records audio. */
public final class VoiceWidget extends AppWidgetProvider {
    public static RemoteViews views(Context context) {
        RemoteViews views=new RemoteViews(context.getPackageName(),R.layout.voice_widget);
        ThemePalette theme=Themes.current(context);
        views.setColorStateList(R.id.widget_surface,"setBackgroundTintList",android.content.res.ColorStateList.valueOf(theme.heroStart));
        views.setTextColor(R.id.widget_title,theme.heroText); views.setTextColor(R.id.widget_subtitle,theme.heroMuted);
        views.setInt(R.id.widget_mic,"setColorFilter",theme.heroText);
        // Route at tap time, so account changes cannot leave a stale widget destination.
        Intent intent=new Intent(context,WidgetLaunchActivity.class).setAction(CapturePreferences.VOICE);
        PendingIntent tap=PendingIntent.getActivity(context,600,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_surface,tap);
        return views;
    }
    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids) { for(int id:ids) manager.updateAppWidget(id,views(context)); }
    @Override public void onAppWidgetOptionsChanged(Context context,AppWidgetManager manager,int id,Bundle options) { manager.updateAppWidget(id,views(context)); }
    public static void refresh(Context context) { AppWidgetManager manager=AppWidgetManager.getInstance(context); int[] ids=manager.getAppWidgetIds(new ComponentName(context,VoiceWidget.class)); if(ids.length>0) new VoiceWidget().onUpdate(context,manager,ids); }
    public static void pin(Context context) {
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        if(manager.isRequestPinAppWidgetSupported()) manager.requestPinAppWidget(new ComponentName(context,VoiceWidget.class),null,null);
        else android.widget.Toast.makeText(context,"Long-press your home screen → Widgets → Simplify.",android.widget.Toast.LENGTH_LONG).show();
    }
}
