package edu.sitcn.allsafeprovidercheck;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.util.Log;

public final class ProviderAccessInstrumentation extends Instrumentation {
    private static final String ALLSAFE = "infosecadventures.allsafe";
    private static final String AUTHORITY = ALLSAFE + ".dataprovider";
    private static final String SCENARIO = "provider-cross-uid";

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        try {
            verifyDenial(result);
            result.putString("result", "PASS " + SCENARIO);
            finish(Activity.RESULT_OK, result);
        } catch (Exception | AssertionError error) {
            result.putString("result", "FAIL " + SCENARIO);
            result.putString("stack", Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void verifyDenial(Bundle result) throws PackageManager.NameNotFoundException {
        Context context = getTargetContext();
        PackageManager packages = context.getPackageManager();
        ComponentName component = new ComponentName(ALLSAFE, ALLSAFE + ".challenges.DataProvider");
        ProviderInfo provider = packages.getProviderInfo(component, PackageManager.ComponentInfoFlags.of(0));
        int helperUid = Process.myUid();
        int allsafeUid = provider.applicationInfo.uid;
        result.putString("helper_uid", Integer.toString(helperUid));
        result.putString("allsafe_uid", Integer.toString(allsafeUid));
        if (helperUid != context.getApplicationInfo().uid || helperUid == allsafeUid
                || packages.checkSignatures(context.getPackageName(), ALLSAFE) != PackageManager.SIGNATURE_NO_MATCH) {
            throw new AssertionError("The check requires an independent UID and signing certificate");
        }
        if (!provider.enabled || !AUTHORITY.equals(provider.authority)
                || provider.exported || provider.grantUriPermissions) {
            throw new AssertionError("The check requires the installed private DataProvider");
        }

        Uri notes = Uri.parse("content://" + AUTHORITY + "/note");
        try (Cursor ignored = context.getContentResolver().query(
                notes, new String[] {"id"}, "id = ?", new String[] {"-1"}, null)) {
            throw new AssertionError("The resolver did not deny the independent app");
        } catch (SecurityException expected) {
            result.putString("provider_access", "SecurityException");
        }
    }
}
