package app.still;

import android.content.*;
import android.content.pm.PackageManager;
import java.util.*;

/** Allowlisted, same-signer companion boundary. No model-supplied packages or URLs. */
public final class CompanionApps {
    public static final String FOOD="app.simplify.savour";
    public static boolean available(Context context) {
        try { context.getPackageManager().getPackageInfo(FOOD,0); return context.getPackageManager().checkSignatures(context.getPackageName(),FOOD)==PackageManager.SIGNATURE_MATCH; } catch(PackageManager.NameNotFoundException absent) { return false; /* diagnostics:expected discovery of an uninstalled add-on */ }
    }
    public static Intent request(Context context,String id,String prompt) {
        UUID.fromString(id); if(prompt==null||prompt.isBlank()||prompt.length()>2000) throw new IllegalArgumentException("Invalid Savour request.");
        if(!available(context)) throw new IllegalStateException("Install the matching Savour companion app to use food memories. No order or reminder change was made.");
        return new Intent().setComponent(new ComponentName(FOOD,FOOD+".HandoffActivity")).putExtra("version",1).putExtra("request_id",id).putExtra("prompt",prompt);
    }
}
