package com.virtualapplications.play;

/** JVM regression tests for fail-closed anti-debugging tracer detection. */
public final class TracerPidPolicyTest {
    private static void check(boolean expected, String status, String label) {
        boolean actual = TracerPidPolicy.isTraced(status);
        if (actual != expected) {
            throw new AssertionError(label + ": esperado=" + expected + ", obtido=" + actual);
        }
    }

    public static void main(String[] args) {
        check(false, "Name:\\tapp_process64\\nState:\\tS (sleeping)\\nTracerPid:\\t0\\n", "processo sem tracer");
        check(true, "Name:\\tapp_process64\\nTracerPid:\\t42\\n", "processo rastreado");
        check(true, "Name:\\tapp_process64\\n", "campo ausente");
        check(true, "TracerPid:\\tunknown\\n", "campo inválido");
        check(true, "TracerPid:\\t-1\\n", "PID negativo");
        check(true, null, "status nulo");
        System.out.println("OK: política TracerPid fail-closed validada (6 cenários).");
    }
}
