package com.virtualapplications.play;

/** JVM tests for strict release-certificate pinning. */
public final class ReleaseSignerPolicyTest {
    private static void expect(boolean expected, boolean actual, String label) {
        if (expected != actual) throw new AssertionError(label + ": esperado=" + expected + ", obtido=" + actual);
    }

    public static void main(String[] args) {
        String pin = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        expect(true, ReleaseSignerPolicy.matches(pin, pin), "fingerprint idêntico");
        expect(true, ReleaseSignerPolicy.matches(pin.toUpperCase(), pin), "hexadecimal maiúsculo");
        expect(true, ReleaseSignerPolicy.matches("  " + pin + "  ", pin), "espaços externos");
        expect(false, ReleaseSignerPolicy.matches("", pin), "pin vazio");
        expect(false, ReleaseSignerPolicy.matches(null, pin), "pin nulo");
        expect(false, ReleaseSignerPolicy.matches(pin, null), "assinatura nula");
        expect(false, ReleaseSignerPolicy.matches(pin.substring(1), pin), "tamanho incorreto");
        expect(false, ReleaseSignerPolicy.matches("g" + pin.substring(1), pin), "caractere inválido");
        expect(false, ReleaseSignerPolicy.matches(pin, "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff"), "certificado divergente");
        System.out.println("OK: política de assinatura release validada (9 cenários).");
    }
}
