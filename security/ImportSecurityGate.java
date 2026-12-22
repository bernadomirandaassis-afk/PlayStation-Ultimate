package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;
import android.util.Log;

/**
 * Import gate for PS2 disc images.
 *
 * The scanner detects the EICAR test signature and computes SHA-256; it is
 * not a general antivirus engine. The format validator checks a raw ISO-9660
 * primary volume descriptor. Passing these checks does not prove a file is
 * malware-free, so the UI must not describe this as a full antivirus scan.
 */
public final class ImportSecurityGate {
    private static final String TAG = "UltimateImportGate";
    public enum Decision { ALLOW, BLOCK_THREAT, BLOCK_UNVERIFIED }

    public static final class GateReport {
        public final Decision decision;
        public final BasicVirusScanner.ScanReport scan;
        public final Ps2DiscImageValidator.Result format;
        private GateReport(Decision decision, BasicVirusScanner.ScanReport scan,
                           Ps2DiscImageValidator.Result format) {
            this.decision = decision;
            this.scan = scan;
            this.format = format;
        }
    }

    private ImportSecurityGate() {}

    public static GateReport checkBeforeImport(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) {
            Log.e(TAG, "Importação bloqueada: arquivo ou acesso inválido.");
            return new GateReport(Decision.BLOCK_UNVERIFIED, null,
                    Ps2DiscImageValidator.Result.ERROR);
        }

        BasicVirusScanner.ScanReport report = BasicVirusScanner.scanDetailed(resolver, uri);
        if (report.result == BasicVirusScanner.Result.DETECTED) {
            Log.e(TAG, "Importação bloqueada: assinatura de teste EICAR detectada.");
            return new GateReport(Decision.BLOCK_THREAT, report,
                    Ps2DiscImageValidator.Result.INVALID_OR_UNSUPPORTED);
        }
        if (report.result != BasicVirusScanner.Result.CLEAN) {
            Log.w(TAG, "Importação bloqueada: análise incompleta (" + report.result + ").");
            return new GateReport(Decision.BLOCK_UNVERIFIED, report,
                    Ps2DiscImageValidator.Result.ERROR);
        }

        Ps2DiscImageValidator.Result format =
                Ps2DiscImageValidator.validate(resolver, uri);
        if (format != Ps2DiscImageValidator.Result.VALID_ISO9660) {
            Log.w(TAG, "Importação bloqueada: arquivo não passou na validação estrutural ISO-9660 (" + format + ").");
            return new GateReport(Decision.BLOCK_UNVERIFIED, report, format);
        }

        Log.i(TAG, "Imagem ISO-9660 validada estruturalmente; SHA-256=" + report.sha256
                + ". Observação: esta verificação não é um antivírus geral.");
        return new GateReport(Decision.ALLOW, report, format);
    }
}
