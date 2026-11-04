package app.simplify.diagnostics;
public final class DiagnosticsApplication extends android.app.Application {
    @Override public void onCreate(){super.onCreate();FailureLog.install(this);}
}
