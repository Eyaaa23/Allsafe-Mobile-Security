package infosecadventures.allsafe.ci;

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;

final class ProviderChecks {
    static void verifyProvider(Context context, boolean baseline, Bundle results) {
        String authority = "infosecadventures.allsafe.dataprovider";
        ComponentName component = new ComponentName(context.getPackageName(),
                "infosecadventures.allsafe.challenges.DataProvider");
        ProviderInfo provider;
        try {
            provider = context.getPackageManager().getProviderInfo(
                    component, PackageManager.ComponentInfoFlags.of(0));
        } catch (PackageManager.NameNotFoundException error) {
            throw new AssertionError("DataProvider is missing", error);
        }
        results.putString("provider_exported", Boolean.toString(provider.exported));
        results.putString("provider_uri_grants", Boolean.toString(provider.grantUriPermissions));
        if (!provider.enabled || !authority.equals(provider.authority)
                || provider.exported != baseline || provider.grantUriPermissions
                || (baseline && (provider.readPermission != null || provider.writePermission != null))) {
            throw new AssertionError("Unexpected DataProvider metadata for this build");
        }
        if (provider.applicationInfo.uid != Process.myUid()) {
            throw new AssertionError("Note CRUD requires the target app UID");
        }

        ContentResolver resolver = context.getContentResolver();
        Uri notes = Uri.parse("content://" + authority + "/note");
        ContentValues values = new ContentValues();
        values.put("user", "ci-dummy");
        values.put("note", "CI dummy note");
        Uri inserted = resolver.insert(notes, values);
        if (inserted == null || ContentUris.parseId(inserted) <= 0) {
            throw new AssertionError("Could not create a dummy note");
        }
        String selection = "id = ?";
        String[] args = {Long.toString(ContentUris.parseId(inserted))};
        try {
            ContentValues change = new ContentValues();
            change.put("note", "CI dummy note updated");
            if (resolver.update(notes, change, selection, args) != 1) {
                throw new AssertionError("Could not update the dummy note");
            }
            try (Cursor row = resolver.query(notes, new String[] {"user", "note"}, selection, args, null)) {
                if (row == null || !row.moveToFirst()
                        || !"ci-dummy".equals(row.getString(0))
                        || !"CI dummy note updated".equals(row.getString(1)) || row.moveToNext()) {
                    throw new AssertionError("Did not read back exactly the updated dummy note");
                }
            }
        } finally {
            if (resolver.delete(notes, selection, args) != 1) {
                throw new AssertionError("Could not clean up the dummy note");
            }
        }
        results.putString("provider_same_app_crud", "pass");
    }
}
