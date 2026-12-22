package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;
import android.util.Log;

/**
 * Mandatory fail-closed gate before a selected file enters the app library.
 *
 * The current scanner only recognizes the EICAR test signature and computes
 * a hash; it does not provide general malware detection or validate supported
 * disc-image formats. Therefore a scan result of CLEAN is not sufficient to
 * authorize import. Imports remain blocked until a real, verified malware
 * engine and disc-format validator are integrated and tested.
 */
public final class ImportSecurityGate {
    private static final String TAG = "UltimateImportGate";
    public enum Decision { ALLOW, BLOCK_THREAT, BLOCK_UNVERIFIED }

    public static final class GateReport {
        public final Decision decision;
        public final BasicVirusScanner.ScanReport scan;
        private GateReport(Decision decision, BasicVirusScanner.ScanReport scan) {
            this.decision = decision;
            this.scan = scan;
        }
    }

    private ImportSecurityGate() {}

    public static GateReport checkBeforeImport(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) {
            Log.e(TAG, "Importação bloqueada: arquivo ou acesso inválido.");
            return new GateReport(Decision.BLOCK_UNVERIFIED, null);
        }
        BasicVirusScanner.ScanReport report = BasicVirusScanner.scanDetailed(resolver, uri);
        if (report.result == BasicVirusScanner.Result.DETECTED) {
            Log.e(TAG, "Importação bloqueada: assinatura de ameaça de teste detectada.");
            return new GateReport(Decision.BLOCK_THREAT, report);
        }
        if (report.result == BasicVirusScanner.Result.CLEAN) {
            Log.w(TAG, "Importação bloqueada: EICAR não foi encontrado, mas não existe análise antimalware geral nem validação de formato.");
            return new GateReport(Decision.BLOCK_UNVERIFIED, report);
        }
        Log.w(TAG, "Importação bloqueada: análise incompleta (" + report.result + ").");
        return new GateReport(Decision.BLOCK_UNVERIFIED, report);
    }
}
