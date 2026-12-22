package com.virtualapplications.play;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Debug;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.SafeBrowsingResponse;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.BufferedReader;
import java.io.FileReader;
import java.security.MessageDigest;
import java.util.Locale;

/** Defense-in-depth runtime checks for the packaged launcher. */
public final class UltimateSecurity {
    private static final String TAG = "UltimateSecurity";
    private static final String LOCAL_ENTRY = "file:///android_asset/ultimate.html";
    // Configure with the SHA-256 of the official release certificate before publishing.
    private static final String EXPECTED_RELEASE_SIGNER_SHA256 = "";

    public static final class RuntimeAudit {
        public final boolean signerPresent;
        public final String signerSha256;
        public final boolean debuggableBuild;
        public final boolean debuggerAttached;
        public final boolean tracedProcess;
        public final boolean testOnlyBuild;

        private RuntimeAudit(boolean signerPresent, String signerSha256,
                             boolean debuggableBuild, boolean debuggerAttached,
                             boolean tracedProcess, boolean testOnlyBuild) {
            this.signerPresent = signerPresent;
            this.signerSha256 = signerSha256;
            this.debuggableBuild = debuggableBuild;
            this.debuggerAttached = debuggerAttached;
            this.tracedProcess = tracedProcess;
            this.testOnlyBuild = testOnlyBuild;
        }

        public boolean hasCriticalIntegrityFailure() { return !signerPresent || testOnlyBuild; }
        public boolean hasDebuggingIndicators() {
            return debuggableBuild || debuggerAttached || tracedProcess;
        }
    }

    private UltimateSecurity() {}

    public static void configureWebView(WebView webView) {
        if (webView == null) throw new IllegalArgumentException("WebView ausente");
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setAllowFileAccess(true);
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
            public android.webkit.WebResourceResponse shouldInterceptRequest(
                    WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (LOCAL_ENTRY.equals(url)
                        || "file:///android_asset/ultimate.js".equals(url)
                        || "file:///android_asset/ultimate.css".equals(url)) {
                    return null;
                }
                Log.w(TAG, "Recurso WebView bloqueado pela lista de permissões.");
                return new android.webkit.WebResourceResponse(
                        "text/plain", "UTF-8", 403, "Forbidden",
                        java.util.Collections.emptyMap(),
                        new java.io.ByteArrayInputStream(new byte[0]));
            }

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
        RuntimeAudit audit = auditRuntime(webView.getContext());
        if (audit.hasCriticalIntegrityFailure()) {
            Log.e(TAG, "FALHA CRÍTICA: pacote sem certificado de assinatura verificável.");
        }
    }

    /** Blocks native startup when package integrity cannot be established. */
    public static boolean isNativeLaunchAllowed(Context context) {
        RuntimeAudit audit = auditRuntime(context);
        if (audit.hasCriticalIntegrityFailure()) {
            Log.e(TAG, "Acesso à biblioteca nativa bloqueado: integridade do pacote não confirmada.");
            return false;
        }
        if (!audit.debuggableBuild) {
            String expected = EXPECTED_RELEASE_SIGNER_SHA256.trim().toLowerCase(Locale.ROOT);
            if (expected.length() != 64 || !expected.equals(audit.signerSha256)) {
                Log.e(TAG, "Acesso bloqueado: certificado oficial de lançamento não configurado ou divergente.");
                return false;
            }
            // Debuggers and ptrace are tolerated in debug builds, but block release startup.
            if (audit.debuggerAttached || audit.tracedProcess) {
                Log.e(TAG, "Acesso bloqueado: depurador ou rastreamento detectado em build release.");
                return false;
            }
        }
        if (audit.hasDebuggingIndicators()) {
            Log.w(TAG, "Indicadores de depuração registrados na auditoria.");
        }
        return true;
    }

    /** Inspects signer metadata and common debugger/tracer indicators. */
    public static RuntimeAudit auditRuntime(Context context) {
        if (context == null) {
            Log.e(TAG, "Auditoria impossível: contexto ausente.");
            return new RuntimeAudit(false, null, false, false, false, true);
        }
        boolean signerPresent = false;
        String signerSha256 = null;
        boolean debuggable = false;
        boolean debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger();
        boolean traced = readTracerPid();
        boolean testOnly = false;
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info;
            Signature[] signers;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                signers = info.signingInfo == null ? null : info.signingInfo.getApkContentsSigners();
            } else {
                info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
                signers = info.signatures;
            }
            if (signers != null && signers.length == 1) {
                signerPresent = true;
                signerSha256 = sha256(signers[0].toByteArray());
                Log.i(TAG, "Certificado de assinatura presente; SHA-256=" + signerSha256);
            } else if (signers != null && signers.length > 1) {
                Log.e(TAG, "Pacote apresenta múltiplos signatários atuais; integridade recusada.");
            } else {
                Log.e(TAG, "ALERTA: assinatura do pacote ausente ou não verificável.");
            }
            ApplicationInfo app = pm.getApplicationInfo(context.getPackageName(), 0);
            debuggable = (app.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
            testOnly = (app.flags & ApplicationInfo.FLAG_TEST_ONLY) != 0;
            if (testOnly) Log.e(TAG, "SINAL CRÍTICO: pacote marcado como TEST_ONLY.");
            if (debuggable) Log.w(TAG, "SINAL DE DEPURAÇÃO: compilação debuggable; esperado no APK de teste.");
        } catch (Exception error) {
            Log.e(TAG, "Auditoria de assinatura incompleta.", error);
        }
        if (debuggerAttached) Log.w(TAG, "SINAL DE DEPURAÇÃO: depurador conectado ou aguardado.");
        if (traced) Log.w(TAG, "SINAL DE INTEGRIDADE: processo aparece rastreado (TracerPid diferente de zero).");
        if (!signerPresent) Log.e(TAG, "Integridade crítica não confirmada.");
        return new RuntimeAudit(signerPresent, signerSha256, debuggable, debuggerAttached, traced, testOnly);
    }

    private static boolean readTracerPid() {
        // Fail closed: an unreadable or malformed process status cannot be
        // treated as proof that no tracer is attached.
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/self/status"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("TracerPid:")) {
                    try {
                        return Integer.parseInt(line.substring("TracerPid:".length()).trim()) != 0;
                    } catch (NumberFormatException error) {
                        Log.e(TAG, "TracerPid inválido; integridade não pode ser confirmada.");
                        return true;
                    }
                }
            }
            Log.e(TAG, "TracerPid ausente; integridade não pode ser confirmada.");
            return true;
        } catch (Exception error) {
            Log.e(TAG, "Não foi possível consultar TracerPid; bloqueio preventivo.", error);
            return true;
        }
    }

    private static String sha256(byte[] data) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder result = new StringBuilder(digest.length * 2);
        for (byte value : digest) result.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        return result.toString();
    }
}
