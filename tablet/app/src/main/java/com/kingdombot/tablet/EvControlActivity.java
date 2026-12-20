package com.kingdombot.tablet;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class EvControlActivity extends Activity {
    private static final String HOME = "https://hydrabot.floot.app/";
    private static final String ALLOWED_HOST = "hydrabot.floot.app";
    private WebView webView;
    private TextView connectionLabel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(5, 12, 28));
        getWindow().setNavigationBarColor(Color.rgb(5, 12, 28));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(5, 12, 28));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(18, 12, 18, 12);
        bar.setBackgroundColor(Color.rgb(10, 27, 52));

        TextView title = new TextView(this);
        title.setText("E.V. CONTROL");
        title.setTextColor(Color.WHITE);
        title.setTextSize(16);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.addView(title, new LinearLayout.LayoutParams(0, -1, 1));

        Button reload = new Button(this);
        reload.setText("RELOAD");
        reload.setOnClickListener(v -> {
            if (webView != null) webView.reload();
        });
        bar.addView(reload, new LinearLayout.LayoutParams(-2, -2));
        page.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        connectionLabel = new TextView(this);
        connectionLabel.setText("Connecting to E.V. Control…");
        connectionLabel.setTextColor(Color.rgb(135, 220, 255));
        connectionLabel.setTextSize(12);
        connectionLabel.setPadding(18, 8, 18, 8);
        page.addView(connectionLabel, new LinearLayout.LayoutParams(-1, -2));

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isAllowed(request.getUrl().getHost());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                try { return !isAllowed(android.net.Uri.parse(url).getHost()); }
                catch (Exception e) { return true; }
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                connectionLabel.setText("Connecting securely…");
            }
            @Override public void onPageFinished(WebView view, String url) {
                connectionLabel.setText("E.V. Control dashboard • secure connection");
            }
            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
                connectionLabel.setText("Secure connection failed. Reload to try again.");
            }
        });
        page.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
        webView.loadUrl(HOME);
    }

    private boolean isAllowed(String host) {
        return ALLOWED_HOST.equalsIgnoreCase(host);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebViewClient(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}