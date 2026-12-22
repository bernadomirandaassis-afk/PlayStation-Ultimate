package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

public final class BasicVirusScannerTest {
    private static final byte[] EICAR = "X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*".getBytes(StandardCharsets.US_ASCII);
    private static ContentResolver resolver(InputStream stream) {
        return new ContentResolver() { public InputStream openInputStream(Uri uri) { return stream; } };
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
        return out.toString();
    }
    public static void main(String[] args) throws Exception {
        byte[] clean = "arquivo de jogo seguro para teste".getBytes(StandardCharsets.UTF_8);
        BasicVirusScanner.ScanReport cleanReport = BasicVirusScanner.scanDetailed(resolver(new ByteArrayInputStream(clean)), Uri.parse("content://test/clean"));
        check(cleanReport.result == BasicVirusScanner.Result.CLEAN, "scanner não encontrou a assinatura EICAR de teste");
        check(cleanReport.bytesScanned == clean.length, "contagem de bytes incorreta");
        check(hex(MessageDigest.getInstance("SHA-256").digest(clean)).equals(cleanReport.sha256), "SHA-256 incorreto");

        InputStream zeroProgressOnce = new InputStream() {
            private final ByteArrayInputStream delegate = new ByteArrayInputStream(clean);
            private boolean stalled;
            @Override public int read() { return delegate.read(); }
            @Override public int read(byte[] bytes, int offset, int length) {
                if (!stalled) { stalled = true; return 0; }
                return delegate.read(bytes, offset, length);
            }
        };
        BasicVirusScanner.ScanReport zeroProgressReport = BasicVirusScanner.scanDetailed(
                resolver(zeroProgressOnce), Uri.parse("content://test/zero-progress"));
        check(zeroProgressReport.result == BasicVirusScanner.Result.CLEAN,
                "stream sem progresso temporário deve ser processado sem travar");
        check(zeroProgressReport.bytesScanned == clean.length,
                "stream sem progresso temporário deve ler todos os bytes");
        check(hex(MessageDigest.getInstance("SHA-256").digest(clean)).equals(zeroProgressReport.sha256),
                "SHA-256 incorreto após leitura sem progresso temporário");

        InputStream persistentZeroBulkReads = new InputStream() {
            private final ByteArrayInputStream delegate = new ByteArrayInputStream(clean);
            @Override public int read() { return delegate.read(); }
            @Override public int read(byte[] bytes, int offset, int length) { return 0; }
        };
        BasicVirusScanner.ScanReport persistentZeroReport = BasicVirusScanner.scanDetailed(
                resolver(persistentZeroBulkReads), Uri.parse("content://test/persistent-zero-progress"));
        check(persistentZeroReport.result == BasicVirusScanner.Result.CLEAN,
                "stream que sempre retorna zero na leitura em bloco deve avançar pelo fallback");
        check(persistentZeroReport.bytesScanned == clean.length,
                "fallback deve processar todos os bytes mesmo com leituras em bloco sempre zeradas");
        check(hex(MessageDigest.getInstance("SHA-256").digest(clean)).equals(persistentZeroReport.sha256),
                "SHA-256 incorreto no fallback de progresso persistente");

        InputStream shortReads = new InputStream() {
            private final ByteArrayInputStream delegate = new ByteArrayInputStream(clean);
            @Override public int read() { return delegate.read(); }
            @Override public int read(byte[] bytes, int offset, int length) {
                return delegate.read(bytes, offset, Math.min(length, 7));
            }
        };
        BasicVirusScanner.ScanReport shortReadReport = BasicVirusScanner.scanDetailed(
                resolver(shortReads), Uri.parse("content://test/short-reads"));
        check(shortReadReport.result == BasicVirusScanner.Result.CLEAN,
                "leituras parciais devem ser processadas corretamente");
        check(shortReadReport.bytesScanned == clean.length,
                "leituras parciais devem cobrir todos os bytes");
        check(hex(MessageDigest.getInstance("SHA-256").digest(clean)).equals(shortReadReport.sha256),
                "SHA-256 incorreto com leituras parciais");

        InputStream failsAfterThreat = new InputStream() {
            private final ByteArrayInputStream delegate = new ByteArrayInputStream(EICAR);
            private boolean failed;
            @Override public int read() throws IOException {
                int value = delegate.read();
                if (value != -1) return value;
                if (!failed) { failed = true; throw new IOException("falha após assinatura"); }
                return -1;
            }
            @Override public int read(byte[] bytes, int offset, int length) throws IOException {
                int value = read();
                if (value == -1) return -1;
                bytes[offset] = (byte) value;
                return 1;
            }
        };
        check(BasicVirusScanner.scanDetailed(resolver(failsAfterThreat),
                Uri.parse("content://test/threat-then-error")).result == BasicVirusScanner.Result.ERROR,
                "falha após detecção não pode ser tratada como análise concluída");

        byte[] split = new byte[65536 + EICAR.length + 19];
        Arrays.fill(split, 0, 65536 - 9, (byte)'A');
        System.arraycopy(EICAR, 0, split, 65536 - 9, EICAR.length);
        Arrays.fill(split, 65536 - 9 + EICAR.length, split.length, (byte)'Z');
        BasicVirusScanner.ScanReport detected = BasicVirusScanner.scanDetailed(resolver(new ByteArrayInputStream(split)), Uri.parse("content://test/eicar"));
        check(detected.result == BasicVirusScanner.Result.DETECTED, "EICAR atravessando buffers deve ser detectado");
        check(detected.bytesScanned == split.length, "scanner deve terminar a leitura após detectar ameaça");
        check(hex(MessageDigest.getInstance("SHA-256").digest(split)).equals(detected.sha256), "SHA-256 da ameaça deve cobrir o arquivo inteiro");

        byte[] repeatedThreats = new byte[EICAR.length * 2 + 23];
        Arrays.fill(repeatedThreats, 0, 11, (byte)'R');
        System.arraycopy(EICAR, 0, repeatedThreats, 11, EICAR.length);
        Arrays.fill(repeatedThreats, 11 + EICAR.length, 11 + EICAR.length + 12, (byte)'S');
        System.arraycopy(EICAR, 0, repeatedThreats, 11 + EICAR.length + 12, EICAR.length);
        BasicVirusScanner.ScanReport repeatedReport = BasicVirusScanner.scanDetailed(
                resolver(new ByteArrayInputStream(repeatedThreats)), Uri.parse("content://test/repeated-eicar"));
        check(repeatedReport.result == BasicVirusScanner.Result.DETECTED,
                "múltiplas ocorrências da assinatura de teste devem continuar bloqueadas");
        check(repeatedReport.bytesScanned == repeatedThreats.length,
                "scanner deve concluir a leitura quando a assinatura aparece mais de uma vez");
        check(hex(MessageDigest.getInstance("SHA-256").digest(repeatedThreats)).equals(repeatedReport.sha256),
                "SHA-256 deve cobrir o arquivo inteiro com assinaturas repetidas");

        BasicVirusScanner.ScanReport emptyReport = BasicVirusScanner.scanDetailed(
                resolver(new ByteArrayInputStream(new byte[0])), Uri.parse("content://test/empty"));
        check(emptyReport.result == BasicVirusScanner.Result.EMPTY,
                "arquivo vazio não pode ser classificado como verificado/limpo");
        check(ImportSecurityGate.checkBeforeImport(resolver(new ByteArrayInputStream(new byte[0])),
                Uri.parse("content://test/empty-gate")).decision == ImportSecurityGate.Decision.BLOCK_UNVERIFIED,
                "gate deve bloquear arquivo vazio");

        check(BasicVirusScanner.scanDetailed(null, Uri.parse("content://test/null")).result == BasicVirusScanner.Result.ERROR, "resolver nulo deve falhar fechado");
        check(BasicVirusScanner.scanDetailed(resolver(new ByteArrayInputStream(clean)), null).result == BasicVirusScanner.Result.ERROR, "URI nula deve falhar fechado");
        InputStream broken = new InputStream() { public int read() throws IOException { throw new IOException("falha simulada"); } };
        check(BasicVirusScanner.scanDetailed(resolver(broken), Uri.parse("content://test/error")).result == BasicVirusScanner.Result.ERROR, "erro de leitura deve falhar fechado");


        ContentResolver deniedResolver = new ContentResolver() {
            @Override public InputStream openInputStream(Uri uri) {
                throw new SecurityException("permissão negada simulada");
            }
        };
        check(BasicVirusScanner.scanDetailed(deniedResolver, Uri.parse("content://test/denied")).result
                == BasicVirusScanner.Result.ERROR,
                "permissão negada pelo provedor deve falhar fechado");

        ContentResolver runtimeFailureResolver = new ContentResolver() {
            @Override public InputStream openInputStream(Uri uri) {
                throw new IllegalStateException("falha de runtime simulada do provedor");
            }
        };
        check(BasicVirusScanner.scanDetailed(runtimeFailureResolver,
                Uri.parse("content://test/runtime-provider-error")).result == BasicVirusScanner.Result.ERROR,
                "exceção de runtime do provedor deve falhar fechado");
        check(ImportSecurityGate.checkBeforeImport(runtimeFailureResolver,
                Uri.parse("content://test/runtime-provider-error-gate")).decision
                == ImportSecurityGate.Decision.BLOCK_UNVERIFIED,
                "gate deve bloquear exceção de runtime do provedor");

        InputStream runtimeReadFailure = new InputStream() {
            @Override public int read() {
                throw new IllegalStateException("falha de runtime simulada durante leitura");
            }
            @Override public int read(byte[] bytes, int offset, int length) {
                throw new IllegalStateException("falha de runtime simulada durante leitura em bloco");
            }
        };
        check(BasicVirusScanner.scanDetailed(resolver(runtimeReadFailure),
                Uri.parse("content://test/runtime-read-error")).result == BasicVirusScanner.Result.ERROR,
                "exceção de runtime durante leitura deve falhar fechado");
        check(ImportSecurityGate.checkBeforeImport(resolver(runtimeReadFailure),
                Uri.parse("content://test/runtime-read-error-gate")).decision
                == ImportSecurityGate.Decision.BLOCK_UNVERIFIED,
                "gate deve bloquear exceção de runtime durante leitura");

        ContentResolver nullStreamResolver = new ContentResolver() {
            @Override public InputStream openInputStream(Uri uri) { return null; }
        };
        check(BasicVirusScanner.scanDetailed(nullStreamResolver, Uri.parse("content://test/null-stream")).result
                == BasicVirusScanner.Result.ERROR,
                "provedor sem fluxo deve falhar fechado");

        InputStream closeFailure = new ByteArrayInputStream(clean) {
            @Override public void close() throws IOException {
                throw new IOException("falha simulada ao fechar");
            }
        };
        check(BasicVirusScanner.scanDetailed(resolver(closeFailure),
                Uri.parse("content://test/close-error")).result == BasicVirusScanner.Result.ERROR,
                "falha ao fechar o fluxo não pode ser considerada análise concluída");

        InputStream runtimeCloseFailure = new ByteArrayInputStream(clean) {
            @Override public void close() {
                throw new IllegalStateException("falha de runtime simulada ao fechar");
            }
        };
        check(BasicVirusScanner.scanDetailed(resolver(runtimeCloseFailure),
                Uri.parse("content://test/runtime-close-error")).result == BasicVirusScanner.Result.ERROR,
                "exceção de runtime ao fechar o fluxo deve falhar fechado");
        check(ImportSecurityGate.checkBeforeImport(resolver(new ByteArrayInputStream(clean) {
            @Override public void close() {
                throw new IllegalStateException("falha de runtime simulada ao fechar");
            }
        }), Uri.parse("content://test/runtime-close-error-gate")).decision
                == ImportSecurityGate.Decision.BLOCK_UNVERIFIED,
                "gate deve bloquear exceção de runtime ao fechar o fluxo");

        check(ImportSecurityGate.checkBeforeImport(deniedResolver, Uri.parse("content://test/denied-gate")).decision
                == ImportSecurityGate.Decision.BLOCK_UNVERIFIED,
                "gate deve bloquear provedor que nega permissão");
        check(ImportSecurityGate.checkBeforeImport(nullStreamResolver,
                Uri.parse("content://test/null-stream-gate")).decision == ImportSecurityGate.Decision.BLOCK_UNVERIFIED,
                "gate deve bloquear provedor que não entrega fluxo");

        check(ImportSecurityGate.checkBeforeImport(resolver(new ByteArrayInputStream(clean)), Uri.parse("content://test/allow")).decision == ImportSecurityGate.Decision.BLOCK_UNVERIFIED, "arquivo sem EICAR ainda deve ser bloqueado enquanto não houver antimalware geral e validação de formato");
        check(ImportSecurityGate.checkBeforeImport(resolver(new ByteArrayInputStream(EICAR)), Uri.parse("content://test/block")).decision == ImportSecurityGate.Decision.BLOCK_THREAT, "gate deve bloquear ameaça detectada");
        check(ImportSecurityGate.checkBeforeImport(null, Uri.parse("content://test/unverified")).decision == ImportSecurityGate.Decision.BLOCK_UNVERIFIED, "gate deve bloquear análise não verificada");
        System.out.println("OK: testes do scanner e da barreira de importação passaram.");
    }
}
