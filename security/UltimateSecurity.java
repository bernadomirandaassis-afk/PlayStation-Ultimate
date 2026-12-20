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

import java.security.MessageDigest;

/**
 * Baseline hardening for the Ultimate launcher.
 * Android's package manager verifies APK signatures at install/update time.
 * This class records runtime security signals; it is not a malware scanner
 * and does not claim to detect every repackaged or compromised build.
 */
public final class UltimateSecurity {
    private static final String TAG = "UltimateSecurity";
    private static final String LOCAL_ENTRY = "file:///android_asset/ultimate.html";

    private UltimateSecurity() {}

    public static void configureWebView(WebView webView) {
        if (webView == null) return;

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true); // Required by the local launcher bridge.
        settings.setAllowFileAccess(true);   // Required for the bundled Android asset.
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setGeolocationEnabled(false);
        settings.setDatabaseEnabled(false);
        settings.setDomStorageEnabled(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(false);
        cookies.setAcceptThirdPartyCookies(webView, false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                // Only the packaged local launcher page may be navigated to.
                return !LOCAL_ENTRY.equals(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !LOCAL_ENTRY.equals(url);
            }
        });
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) ->
            Log.w(TAG, "Download bloqueado na interface local."));
        auditRuntime(webView.getContext());
    }

    public static void auditRuntime(Context context) {
        if (context == null) return;
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info;
            if (Build.VERSION.SDK_INT >=  P) {
                info = pm.getPackageInfo(context.getPackageName(),
                    PackageManager.GET_SIGNING_CERTIFICATES);
                if (info.signingInfo == null ||
                    info.signingInfo.getApkContentsSigners() == null ||
                    info.signingInfo.getApkContentsSigners().length == 0) {
                    Log.e(TAG, "ALERTA: assinatura do pacote não foi confirmada.");
                } else {
                    Log.i(TAG, "Assinatura do pacote presente; validação criptográfica feita pelo Android.");
                }
            } else {
                info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
                if (info.signatures == null || info.signatures.length == 0) {
                    Log.e(TAG, "ALERTA: pacote sem assinatura reportada pelo Android.");
                } else {
                    Log.i(TAG, "Assinatura do pacote presente; validação feita pelo Android.");
                }
            }

            ApplicationInfo app = pm.getApplicationInfo(context.getPackageName(), 0);
            if ((app.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                Log.w(TAG, "AVISO: esta compilação permite depuração. Use uma versão de lançamento para distribuição.");
            }
            if (Debug.isDebuggerConnected()) {
                Log.w(TAG, "AVISO: depurador conectado.");
            }
        } catch (Exception error) {
            Log.e(TAG, "Não foi possível concluir a auditoria de segurança.", error);
        }
    }

    private static final int P = Build.VERSION_CODES.P;
}
