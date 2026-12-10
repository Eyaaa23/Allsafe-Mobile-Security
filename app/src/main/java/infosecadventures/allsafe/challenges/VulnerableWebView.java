package infosecadventures.allsafe.challenges;

import android.net.Uri;
import android.os.Build;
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

public class VulnerableWebView extends Fragment {
    private static final String TRUSTED_HOST = "developer.android.com";

    private static boolean isTrustedHttps(Uri uri) {
        if (uri == null) {
            return false;
        }
        String authority = uri.getEncodedAuthority();
        return "https".equalsIgnoreCase(uri.getScheme())
                && TRUSTED_HOST.equalsIgnoreCase(uri.getHost())
                && authority != null && !authority.contains("@")
                && (uri.getPort() == -1 || uri.getPort() == 443);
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isTrustedHttps(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !isTrustedHttps(Uri.parse(url));
            }
        });
        view.findViewById(R.id.execute).setOnClickListener(v -> {
            String input = payload.getText() == null ? "" : payload.getText().toString().trim();
            if (input.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "No input provided!");
                return;
            }
            Uri candidate = Uri.parse(input);
            if (candidate.getScheme() != null) {
                if (isTrustedHttps(candidate)) {
                    webView.loadUrl(candidate.toString());
                } else {
                    SnackUtil.INSTANCE.simpleMessage(requireActivity(),
                            "Blocked: only the approved HTTPS documentation site is allowed.");
                }
                return;
            }
            // Literal text only: user-supplied HTML never executes as application content.
            String safeMarkup = "<!doctype html><html><meta charset='utf-8'>"
                    + "<body><pre style='white-space:pre-wrap;overflow-wrap:anywhere'>"
                    + TextUtils.htmlEncode(input)
                    + "</pre></body></html>";
            webView.loadDataWithBaseURL(null, safeMarkup, "text/html", "UTF-8", null);
        });
        return view;
    }
}
