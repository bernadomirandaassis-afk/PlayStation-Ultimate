package com.virtualapplications.play;

import android.content.ContentResolver;
import android.net.Uri;
import android.util.Log;

/**
 * Mandatory fail-closed gate before a selected file enters the app library.
 * CLEAN means only that the checks currently implemented passed; it is not
 * a guarantee that the file is free from every malware family.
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
        if (report.result == BasicVirusScanner.Result.CLEAN) {
            Log.i(TAG, "Verificações disponíveis concluídas. SHA-256=" + report.sha256
                    + " bytes=" + report.bytesScanned);
            return new GateReport(Decision.ALLOW, report);
        }
        if (report.result == BasicVirusScanner.Result.DETECTED) {
            Log.e(TAG, "Importação bloqueada: assinatura de ameaça de teste detectada.");
            return new GateReport(Decision.BLOCK_THREAT, report);
        }
        Log.w(TAG, "Importação bloqueada: análise incompleta (" + report.result + ").");
        return new GateReport(Decision.BLOCK_UNVERIFIED, report);
    }
}
