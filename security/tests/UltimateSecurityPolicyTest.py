#!/usr/bin/env python3
"""Regression checks for the local WebView launcher security policy."""
from html.parser import HTMLParser
from pathlib import Path
import re
import sys

HTML = Path("app/src/main/assets/index.html")
JS = Path("app/src/main/assets/ultimate.js")
CSS = Path("app/src/main/assets/ultimate.css")
SECURITY = Path("security/UltimateSecurity.java")

class PageParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.csp = None
        self.scripts = []
    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "meta" and attrs.get("http-equiv", "").lower() == "content-security-policy":
            self.csp = attrs.get("content", "")
        if tag == "script":
            self.scripts.append((attrs.get("src"), attrs.get("type")))

def fail(message):
    print("FALHA:", message)
    sys.exit(1)

page = PageParser()
page.feed(HTML.read_text(encoding="utf-8"))
if not page.csp:
    fail("CSP ausente na página inicial.")
directives = {}
for item in page.csp.split(";"):
    words = item.strip().split()
    if words:
        directives[words[0]] = words[1:]

required = {
    "default-src": ["'none'"],
    "script-src": ["'self'"],
    "style-src": ["'self'"],
    "connect-src": ["'none'"],
    "object-src": ["'none'"],
    "base-uri": ["'none'"],
    "form-action": ["'none'"],
    "frame-src": ["'none'"],
    "child-src": ["'none'"],
    "worker-src": ["'none'"],
    "media-src": ["'none'"],
    "font-src": ["'none'"],
}
for name, expected in required.items():
    if directives.get(name) != expected:
        fail(f"Diretiva CSP {name} ausente ou permissiva: {directives.get(name)}")
if "'unsafe-inline'" in directives.get("script-src", []):
    fail("JavaScript inline está permitido.")
if not page.scripts or any(not src for src, _ in page.scripts):
    fail("Foi encontrado script inline ou a página não referencia scripts externos.")
if page.scripts != [("games.js", None), ("ultimate.js", None)]:
    fail(f"Scripts inesperados na página: {page.scripts}")

links = re.findall(r'<link\b[^>]*rel=["\']stylesheet["\'][^>]*href=["\']([^"\']+)["\']', HTML.read_text(encoding="utf-8"), re.IGNORECASE)
if links != ["ultimate.css"] or not CSS.is_file():
    fail(f"Folha de estilos local ausente ou inesperada: {links}")
if re.search(r"<style\b|\sstyle=", HTML.read_text(encoding="utf-8"), re.IGNORECASE):
    fail("Estilos inline encontrados; a CSP deve permitir somente CSS local.")

js = JS.read_text(encoding="utf-8")
if "AndroidBridge.openNativeLibrary" not in js:
    fail("A ponte local de abertura da biblioteca não foi encontrada.")
if re.search(r"https?://|wss?://", js, re.IGNORECASE):
    fail("O JavaScript local contém destino de rede inesperado.")
bridge_methods = set(re.findall(r"AndroidBridge\.([A-Za-z_$][\w$]*)", js))
if bridge_methods != {"openNativeLibrary"}:
    fail(f"A página usa métodos de ponte não autorizados: {sorted(bridge_methods)}")

print("OK: CSP restritiva, sem JavaScript/estilos inline e com recursos locais únicos.")
security_source = SECURITY.read_text(encoding="utf-8")
if '"file:///android_asset/ultimate.css".equals(url)' not in security_source:
    fail("A folha de estilos local não está na lista de permissões da WebView.")
if "shouldInterceptRequest" not in security_source:
    fail("A WebView não possui filtro explícito de sub-recursos.")
if '"file:///android_asset/games.js".equals(url)' not in security_source:\n    fail("O catálogo local autorizado não está na lista de permissões.")\nif '"file:///android_asset/ultimate.js".equals(url)' not in security_source:
    fail("O script local autorizado não está na lista de permissões.")
if "WebResourceResponse" not in security_source or "403" not in security_source:
    fail("Recursos fora da lista de permissões não são bloqueados explicitamente.")

print("OK: JavaScript sem destinos de rede e com apenas openNativeLibrary na ponte.")
print("OK: WebView permite somente o documento, o script e a folha de estilos locais esperados.")

required_security_controls = [
    "setAllowContentAccess(false)",
    "setAllowFileAccessFromFileURLs(false)",
    "setAllowUniversalAccessFromFileURLs(false)",
    "setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW)",
    "setBlockNetworkLoads(true)",
    "setAcceptCookie(false)",
    "setAcceptThirdPartyCookies(webView, false)",
    "setSafeBrowsingEnabled(true)",
    "setDownloadListener",
    "EXPECTED_RELEASE_SIGNER_SHA256",
    "ReleaseSignerPolicy.matches(EXPECTED_RELEASE_SIGNER_SHA256, audit.signerSha256)",
    "Debug.isDebuggerConnected()",
    "readTracerPid()",
    "signers.length == 1",
    "ApplicationInfo.FLAG_TEST_ONLY",
    "testOnlyBuild",
]
for control in required_security_controls:
    if control not in security_source:
        fail(f"Controle de segurança ausente: {control}")

if 'private static final String EXPECTED_RELEASE_SIGNER_SHA256 = "";' not in security_source:
    fail("O fingerprint oficial não deve ser inventado nem substituído por um valor de teste.")
if "if (!audit.debuggableBuild)" not in security_source:
    fail("Builds não depuráveis não estão sujeitas à validação do certificado oficial.")

if "if (audit.debuggerAttached || audit.tracedProcess)" not in security_source:
    fail("Builds release não bloqueiam depurador ou processo rastreado.")
if "Acesso bloqueado: depurador ou rastreamento detectado em build release." not in security_source:
    fail("Ausente o bloqueio explícito de depuração em builds release.")

if "Não foi possível consultar TracerPid; bloqueio preventivo." not in security_source:
    fail("Falha ao consultar TracerPid não está configurada para bloquear preventivamente.")
if "TracerPidPolicy.isTraced(status.toString())" not in security_source:
    fail("A leitura de TracerPid não usa a política fail-closed testada.")

print("OK: controles WebView, auditoria de execução e bloqueio fail-closed de builds release verificados.")


# Keep the source HTML, packaged asset name, and runtime WebView URL in sync.
WORKFLOW = Path(".github/workflows/compilar-android.yml")
workflow = WORKFLOW.read_text(encoding="utf-8")
if "cp app/src/main/assets/index.html Play-source/build_android/src/main/assets/ultimate.html" not in workflow:
    fail("O workflow não empacota index.html como ultimate.html.")
if 'webView.loadUrl("file:///android_asset/ultimate.html")' not in workflow:
    fail("O launcher Android não abre o documento ultimate.html esperado.")
if 'private static final String LOCAL_ENTRY = "file:///android_asset/ultimate.html";' not in security_source:
    fail("A allowlist da WebView não corresponde ao documento inicial empacotado.")

print("OK: documento inicial, asset empacotado e allowlist da WebView permanecem sincronizados.")
