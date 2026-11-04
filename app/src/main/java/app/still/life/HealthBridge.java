package app.still.life;

import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import org.json.*;
import java.time.*;

/** Foreground-only optional Health Connect summary; no background/history/route permissions. */
public final class HealthBridge {
    public static final String STEPS="android.permission.health.READ_STEPS",EXERCISE="android.permission.health.READ_EXERCISE";
    public interface Callback { void complete(String text); }
    public static boolean allowed(Context c) { return Build.VERSION.SDK_INT>=34&&(c.checkSelfPermission(STEPS)==PackageManager.PERMISSION_GRANTED||c.checkSelfPermission(EXERCISE)==PackageManager.PERMISSION_GRANTED); }
    public static Intent settings(Context c) { return new Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").putExtra(Intent.EXTRA_PACKAGE_NAME,c.getPackageName()); }
    public static void readWeek(Context c,Callback callback) {
        if(!allowed(c)) {app.simplify.diagnostics.FailureLog.signal("HealthBridge","read_week","permission_unavailable",null,""); callback.complete("Health Connect is optional. No permission or data connection is available yet; your manual logs remain the main source."); return; }
        Framework.read(c,callback);
    }
    private static final class Framework {
        static void read(Context c,Callback callback) {
            try {
                var manager=c.getSystemService(android.health.connect.HealthConnectManager.class); if(manager==null) {app.simplify.diagnostics.FailureLog.signal("HealthBridge","read_week","service_unavailable",null,""); callback.complete("Health Connect is unavailable on this device."); return; }
                Instant end=Instant.now(),start=LocalDate.now().minusDays(6).atStartOfDay(ZoneId.systemDefault()).toInstant();
                var range=new android.health.connect.TimeInstantRangeFilter.Builder().setStartTime(start).setEndTime(end).build();
                var request=new android.health.connect.AggregateRecordsRequest.Builder<Long>(range);
                boolean steps=c.checkSelfPermission(STEPS)==PackageManager.PERMISSION_GRANTED,exercise=c.checkSelfPermission(EXERCISE)==PackageManager.PERMISSION_GRANTED;
                if(steps) request.addAggregationType(android.health.connect.datatypes.StepsRecord.STEPS_COUNT_TOTAL);
                if(exercise) request.addAggregationType(android.health.connect.datatypes.ExerciseSessionRecord.EXERCISE_DURATION_TOTAL);
                manager.aggregate(request.build(),c.getMainExecutor(),new OutcomeReceiver<android.health.connect.AggregateRecordsResponse<Long>,android.health.connect.HealthConnectException>() {
                    public void onResult(android.health.connect.AggregateRecordsResponse<Long> result) {
                        Long count=steps?result.get(android.health.connect.datatypes.StepsRecord.STEPS_COUNT_TOTAL):null,duration=exercise?result.get(android.health.connect.datatypes.ExerciseSessionRecord.EXERCISE_DURATION_TOTAL):null;
                        callback.complete("Health Connect, last 7 days:\n"+(count==null?"No step records available.":count+" steps recorded.")+"\n"+(duration==null?"No exercise-session records available.":(duration/60000)+" exercise minutes recorded.")+"\nThese are supporting data, not added to your manual total, to avoid double counting. Missing records do not prove inactivity.");
                    }
                    public void onError(android.health.connect.HealthConnectException error) {app.simplify.diagnostics.FailureLog.capture("HealthBridge","read_records",error); callback.complete("Health Connect could not return a summary. Your manual logs are unchanged; check permissions and Samsung Health’s Health Connect sync."); }
                });
            } catch(Exception e) {app.simplify.diagnostics.FailureLog.capture("HealthBridge","catch_1",e); callback.complete("Health Connect is unavailable right now. Manual activity logs still work."); }
        }
    }
}
