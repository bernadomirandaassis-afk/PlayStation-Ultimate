package com.virtualapplications.play;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Debug;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.SafeBrowsingResponse;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Defense-in-depth hardening for the packaged launcher. */
public final class UltimateSecurity {
    private static final String TAG = "UltimateSecurity";
    private static final String LOCAL_ENTRY = "file:///android_asset/ultimate.html";
    private UltimateSecurity() {}

    public static void configureWebView(WebView webView) {
        if (webView == null) throw new IllegalArgumentException("WebView ausente");
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true); // Required by the bundled local bridge.
        settings.setAllowFileAccess(true);   // Required for the packaged HTML asset.
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setGeolocationEnabled(false);
        settings.setDatabaseEnabled(false);
        settings.setDomStorageEnabled(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setBlockNetworkLoads(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) settings.setSafeBrowsingEnabled(true);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(false);
        cookies.setAcceptThirdPartyCookies(webView, false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !LOCAL_ENTRY.equals(request.getUrl().toString());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !LOCAL_ENTRY.equals(url);
            }
            @Override
            public void onSafeBrowsingHit(WebView view, WebResourceRequest request,
                                          int threatType, SafeBrowsingResponse response) {
                Log.e(TAG, "Safe Browsing bloqueou um destino perigoso.");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) response.backToSafety(true);
            }
        });
        webView.setDownloadListener((url, agent, disposition, mime, length) ->
            Log.w(TAG, "Download bloqueado na interface local."));
        auditRuntime(webView.getContext());
    }

    public static void auditRuntime(Context context) {
        if (context == null) return;
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (info.signingInfo == null || info.signingInfo.getApkContentsSigners() == null
                        || info.signingInfo.getApkContentsSigners().length == 0) {
                    Log.e(TAG, "ALERTA: assinatura do pacote não confirmada.");
                } else {
                    Log.i(TAG, "Assinatura do pacote presente; validação criptográfica feita pelo Android.");
                }
            } else {
                info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
                if (info.signatures == null || info.signatures.length == 0)
                    Log.e(TAG, "ALERTA: pacote sem assinatura reportada.");
                else Log.i(TAG, "Assinatura do pacote presente; validação feita pelo Android.");
            }
            ApplicationInfo app = pm.getApplicationInfo(context.getPackageName(), 0);
            if ((app.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0)
                Log.w(TAG, "AVISO: compilação depurável; esperado em teste, não em lançamento.");
            if (Debug.isDebuggerConnected() || Debug.waitingForDebugger())
                Log.w(TAG, "AVISO: depurador conectado ou aguardado.");
        } catch (Exception error) {
            Log.e(TAG, "Auditoria de segurança incompleta.", error);
        }
    }
}
