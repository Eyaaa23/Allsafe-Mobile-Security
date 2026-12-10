package infosecadventures.allsafe.ci;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Menu;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeoutException;

public final class SmokeInstrumentation extends Instrumentation {
    private static final String PACKAGE = "infosecadventures.allsafe";
    private static final String CONTROL_KEY = "ci_unrelated_setting";
    private static final String CONTROL_VALUE = "preserved_ci_value";
    private static final String USERNAME = "ci_course_user";
    private static final String PASSWORD = "ci_course_password";
    private static final String LOG_SAMPLE = "ci_course_log_sample";
    private static final String LOG_REPEAT = "ci_course_log_repeat";
    private static final long VISIBILITY_TIMEOUT_MS = 8_000;
    private Bundle arguments;
    private boolean before;
    private Activity activity;

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        this.arguments = arguments;
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        String scenario = arguments.getString("scenario", "");
        String phase = arguments.getString("phase", "");
        before = "before".equals(phase);
        try {
            require(before || "after".equals(phase), "Expected phase before or after");
            switch (scenario) {
                case "logging":
                    logging();
                    break;
                case "preferences":
                    preferences();
                    break;
                case "migration":
                    migration();
                    break;
                case "provider":
                    ProviderChecks.verifyProvider(getTargetContext(), before, result);
                    break;
                case "login":
                    login();
                    break;
                case "login-bound-arguments":
                    loginBoundArguments();
                    break;
                case "webview":
                    webview();
                    break;
                case "additional-components":
                    require(!before, "Only the hardened app has private components");
                    AdditionalHardeningChecks.verifyComponentsAndNotes(getTargetContext(), result);
                    break;
                case "cryptography":
                    require(!before, "Only the hardened app has secure cryptography");
                    AdditionalHardeningChecks.verifyCryptography(getTargetContext(), result);
                    break;
                default:
                    throw new AssertionError("Unknown scenario " + scenario);
            }
            result.putString("result", "PASS " + scenario);
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("result", "FAIL " + scenario);
            result.putString("stack", android.util.Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void logging() throws Exception {
        launch();
        navigate("nav_insecure_logging", "secret");
        for (String sample : new String[] {LOG_SAMPLE, LOG_REPEAT}) {
            onMain(() -> {
                EditText field = find("secret");
                field.setText(sample);
                field.onEditorAction(EditorInfo.IME_ACTION_DONE);
                if (!before) {
                    require(field.length() == 0, "The submitted input was still in the field");
                }
                return null;
            });
            if (!before) {
                expectSnackbar("Input submitted.");
                dismissSnackbar();
            }
        }
    }

    private void webview() throws Exception {
        require(!before, "Only the hardened app has the safe WebView");
        launch();
        navigate("nav_vulnerable_web_view", "execute");
        onMain(() -> {
            android.webkit.WebView web = find("webView");
            android.webkit.WebSettings settings = web.getSettings();
            require(!settings.getJavaScriptEnabled(), "JavaScript remained enabled");
            require(!settings.getAllowFileAccess(), "File access remained enabled");
            require(!settings.getAllowContentAccess(), "Content access remained enabled");
            require(settings.getMixedContentMode()
                            == android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW,
                    "HTTP mixed content was allowed");
            EditText field = find("payload");
            field.setText("http://example.com");
            require(find("execute").performClick(), "WebView input button failed");
            return null;
        });
        expectSnackbar("Blocked: only the approved HTTPS documentation site is allowed.");
        dismissSnackbar();
        onMain(() -> {
            EditText field = find("payload");
            field.setText("<script>alert('ci')</script>");
            require(find("execute").performClick(), "Escaped HTML demo failed");
            return null;
        });
    }

    private void preferences() throws Exception {
        launch();
        navigate("nav_insecure_shared_preferences", "register");
        fillAndPress("", "", "", "register");
        expectSnackbar("Please, fill out the form!");
        dismissSnackbar();
        fillAndPress(USERNAME, PASSWORD, "different_dummy_confirmation", "register");
        expectSnackbar("Passwords don't match!");
        dismissSnackbar();
        fillAndPress(USERNAME, PASSWORD, PASSWORD, "register");
        expectSnackbar(before ? "Successful registration!" : "Form validated.");
        SharedPreferences preferences = userPreferences();
        if (before) {
            require(USERNAME.equals(preferences.getString("username", null)), "Baseline username was absent");
            require(PASSWORD.equals(preferences.getString("password", null)), "Baseline password was absent");
            require(preferences.edit().putString(CONTROL_KEY, CONTROL_VALUE).commit(),
                    "Could not write the unrelated dummy preference");
        } else {
            assertCleanPreferences(preferences);
        }
    }

    private void migration() throws Exception {
        require(!before, "The migration check requires the updated APK");
        launch();
        assertCleanPreferences(userPreferences());
        // Android may still be writing the asynchronous migration when the UI appears.
        File preferencesFile = new File(getTargetContext().getDataDir(), "shared_prefs/user.xml");
        long deadline = SystemClock.uptimeMillis() + VISIBILITY_TIMEOUT_MS;
        do {
            try {
                String persisted = new String(Files.readAllBytes(preferencesFile.toPath()),
                        StandardCharsets.UTF_8);
                if (!persisted.contains(USERNAME) && !persisted.contains(PASSWORD)
                        && persisted.contains(CONTROL_VALUE)) {
                    return;
                }
            } catch (IOException inProgress) {
                // The preferences file can be momentarily absent during atomic replacement.
            }
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("The migration did not update the preferences file on disk");
    }

    private SharedPreferences userPreferences() {
        return getTargetContext().getSharedPreferences("user", Context.MODE_PRIVATE);
    }

    private void assertCleanPreferences(SharedPreferences preferences) {
        require(!preferences.contains("username"), "The username key still exists");
        require(!preferences.contains("password"), "The password key still exists");
        require(CONTROL_VALUE.equals(preferences.getString(CONTROL_KEY, null)),
                "The unrelated dummy preference did not survive");
    }

    private void login() throws Exception {
        launch();
        navigate("nav_sql_injection", "login");

        // Seed a valid disposable account in the App's existing database.
        String hash = seedAccount(USERNAME);

        if (before) {
            String wrong = submitAndReadToast("wrong_dummy_password", false);
            require(!wrong.contains(USERNAME) && !wrong.contains(hash),
                    "Wrong password displayed account information");
            String right = submitAndReadToast(PASSWORD, true);
            require(right.contains("User: " + USERNAME) && right.contains("Pass: " + hash),
                    "Baseline valid login did not display the fixture account and hash");
        } else {
            fillAndPress(USERNAME, "wrong_dummy_password", null, "login");
            expectSnackbar("Invalid username or password.");
            dismissSnackbar();
            fillAndPress(USERNAME, PASSWORD, null, "login");
            String feedback = expectSnackbar("Login successful.");
            require(!feedback.contains(hash), "Login feedback contained the stored hash");
        }
    }

    private void loginBoundArguments() throws Exception {
        require(!before, "Bound-argument checks require the hardened APK");
        launch();
        navigate("nav_sql_injection", "login");

        String punctuationUsername = "lab--O'Neil";
        seedAccount(punctuationUsername);
        seedAccount(USERNAME);

        fillAndPress(punctuationUsername, "wrong_dummy_password", null, "login");
        expectSnackbar("Invalid username or password.");
        dismissSnackbar();
        fillAndPress(punctuationUsername, PASSWORD, null, "login");
        expectSnackbar("Login successful.");
        dismissSnackbar();
        fillAndPress(USERNAME, PASSWORD, null, "login");
        expectSnackbar("Login successful.");
    }

    private String seedAccount(String username) throws Exception {
        String hash = hash(PASSWORD);
        try (SQLiteDatabase db = getTargetContext().openOrCreateDatabase("allsafe",
                Context.MODE_PRIVATE, null)) {
            ContentValues account = new ContentValues();
            account.put("username", username);
            account.put("password", hash);
            db.insertOrThrow("user", null, account);
        }
        return hash;
    }

    private String submitAndReadToast(String password, boolean expectToast) throws Exception {
        FutureTask<Void> submit = new FutureTask<>(() -> {
            fillAndPress(USERNAME, password, null, "login");
            return null;
        });
        AccessibilityEvent event;
        try {
            event = getUiAutomation().executeAndWaitForEvent(
                    submit,
                    signal -> signal.getEventType() == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
                            && android.text.TextUtils.equals(PACKAGE, signal.getPackageName())
                            && android.text.TextUtils.equals("android.widget.Toast", signal.getClassName()),
                    VISIBILITY_TIMEOUT_MS);
        } catch (TimeoutException timeout) {
            submit.get();
            if (expectToast) {
                throw timeout;
            }
            // Android may omit the accessibility event for the baseline's empty response.
            return "";
        }
        try {
            submit.get();
            return android.text.TextUtils.join(" ", event.getText());
        } finally {
            event.recycle();
        }
    }

    private void fillAndPress(String user, String password, String confirmation, String button) throws Exception {
        onMain(() -> {
            EditText userField = find("username");
            EditText passwordField = find("password");
            userField.setText(user);
            passwordField.setText(password);
            if (confirmation != null) {
                EditText confirmationField = find("passwordAgain");
                confirmationField.setText(confirmation);
            }
            require(find(button).performClick(), "No click handler for " + button);
            return null;
        });
    }

    private String expectSnackbar(String expected) throws Exception {
        String seen = null;
        long deadline = SystemClock.uptimeMillis() + VISIBILITY_TIMEOUT_MS;
        do {
            seen = onMain(() -> {
                TextView message = find("snackbar_text");
                return message == null || !message.isShown() ? null : message.getText().toString();
            });
            if (expected.equals(seen)) {
                return seen;
            }
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Expected UI message " + expected + " but observed " + seen);
    }

    private void dismissSnackbar() throws Exception {
        onMain(() -> {
            View button = find("snackbar_action");
            require(button != null && button.performClick(), "Could not dismiss the UI message");
            return null;
        });
    }

    private void launch() {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .setClassName(PACKAGE, PACKAGE + ".MainActivity")
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity = startActivitySync(intent);
        waitForIdleSync();
    }

    private void navigate(String destination, String control) throws Exception {
        onMain(() -> {
            View navigation = find("nav_view");
            Menu menu = (Menu) navigation.getClass().getMethod("getMenu").invoke(navigation);
            require(menu.performIdentifierAction(id(destination), 0), "Cannot open " + destination);
            return null;
        });
        long deadline = SystemClock.uptimeMillis() + VISIBILITY_TIMEOUT_MS;
        do {
            if (onMain(() -> find(control) != null)) {
                return;
            }
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Control did not appear for " + destination);
    }

    private int id(String name) {
        return activity.getResources().getIdentifier(name, "id", PACKAGE);
    }

    private <T extends View> T find(String name) {
        return activity.findViewById(id(name));
    }

    private <T> T onMain(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        runOnMainSync(task);
        return task.get();
    }

    private static String hash(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("MD5").digest(value.getBytes(StandardCharsets.UTF_8));
        return String.format("%032x", new BigInteger(1, digest));
    }

    private static void require(boolean condition, String detail) {
        if (!condition) {
            throw new AssertionError(detail);
        }
    }
}
