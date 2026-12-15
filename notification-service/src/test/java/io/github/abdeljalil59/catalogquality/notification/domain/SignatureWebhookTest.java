package io.github.abdeljalil59.catalogquality.notification.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SignatureWebhookTest {

    private static final String SECRET = "secret-du-vendeur";
    private static final long HORODATAGE = 1700000000L;
    private static final String CORPS = "{\"type\":\"ModeleSoumis\"}";

    @Test
    void laSignatureCorrespondALaValeurDeReference() {
        assertEquals(
                "sha256=193af7a92a94eec98b413c33086d281dec772412d0d494eb8e2c65682e7b9f12",
                SignatureWebhook.signer(SECRET, HORODATAGE, CORPS));
    }

    @Test
    void verifierAccepteUneSignatureValide() {
        String signature = SignatureWebhook.signer(SECRET, HORODATAGE, CORPS);

        assertTrue(SignatureWebhook.verifier(SECRET, HORODATAGE, CORPS, signature));
    }

    @Test
    void verifierRefuseUnMessageUnSecretOuUneDateModifies() {
        String signature = SignatureWebhook.signer(SECRET, HORODATAGE, CORPS);

        assertFalse(SignatureWebhook.verifier(SECRET, HORODATAGE, CORPS + " ", signature));
        assertFalse(SignatureWebhook.verifier("autre-secret", HORODATAGE, CORPS, signature));
        assertFalse(SignatureWebhook.verifier(SECRET, HORODATAGE + 1, CORPS, signature));
    }

    @Test
    void verifierRefuseUneSignatureAbsente() {
        assertFalse(SignatureWebhook.verifier(SECRET, HORODATAGE, CORPS, null));
    }
}