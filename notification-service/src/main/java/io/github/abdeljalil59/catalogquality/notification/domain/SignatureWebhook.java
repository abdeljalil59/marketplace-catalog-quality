package io.github.abdeljalil59.catalogquality.notification.domain;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class SignatureWebhook {

    private static final String ALGORITHME = "HmacSHA256";
    private static final String PREFIXE = "sha256=";

    private SignatureWebhook() {
    }

    public static String signer(String secret, long horodatage, String corps) {
        try {
            Mac mac = Mac.getInstance(ALGORITHME);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHME));
            byte[] empreinte = mac.doFinal((horodatage + "." + corps).getBytes(StandardCharsets.UTF_8));
            return PREFIXE + HexFormat.of().formatHex(empreinte);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Signature impossible", e);
        }
    }

    public static boolean verifier(String secret, long horodatage, String corps, String signatureRecue) {
        if (signatureRecue == null) {
            return false;
        }
        String attendue = signer(secret, horodatage, corps);
        return MessageDigest.isEqual(
                attendue.getBytes(StandardCharsets.UTF_8),
                signatureRecue.getBytes(StandardCharsets.UTF_8));
    }
}