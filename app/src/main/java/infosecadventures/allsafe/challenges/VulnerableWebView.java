package infosecadventures.allsafe.challenges;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;

import infosecadventures.allsafe.R;
import infosecadventures.allsafe.utils.SnackUtil;

/**
 * Only HTTPS navigation is permitted. Untrusted HTML input is rendered as text,
 * not executed as markup or JavaScript.
 */
public class VulnerableWebView extends Fragment {

    private static boolean isHttpsUrl(Uri uri) {
        return "https".equalsIgnoreCase(uri.getScheme())
                && uri.getHost() != null
                && !uri.getHost().isEmpty();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_vulnerable_web_view, container, false);
        TextInputEditText payload = view.findViewById(R.id.payload);
        WebView webView = view.findViewById(R.id.webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setDomStorageEnabled(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (request.isForMainFrame() && !isHttpsUrl(request.getUrl())) {
                    return true;
                }
                return false;
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !isHttpsUrl(Uri.parse(url));
            }
        });

        view.findViewById(R.id.execute).setOnClickListener(v -> {
            String input = payload.getText() == null
                    ? "" : payload.getText().toString().trim();
            if (input.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "No input provided!");
                return;
            }

            Uri uri = Uri.parse(input);
            if (isHttpsUrl(uri)) {
                webView.loadUrl(input);
            } else if (uri.getScheme() != null || input.startsWith("//")) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Only HTTPS URLs are allowed.");
            } else {
                String escaped = TextUtils.htmlEncode(input);
                String safeHtml = "<!doctype html><html><head><meta charset=\"utf-8\">"
                        + "</head><body><pre style=\"white-space:pre-wrap\">"
                        + escaped + "</pre></body></html>";
                webView.loadDataWithBaseURL(null, safeHtml, "text/html", "UTF-8", null);
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Input displayed safely as text.");
            }
        });
        return view;
    }
}
