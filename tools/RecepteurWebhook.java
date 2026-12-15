import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Faux serveur d'un vendeur, pour essayer les webhooks a la main.
 * Lancement : java tools/RecepteurWebhook.java [secret] [nombre de reponses 500 a faire d'abord]
 */
public class RecepteurWebhook {

    public static void main(String[] args) throws Exception {
        String secret = args.length > 0 ? args[0] : "secret-du-vendeur";
        AtomicInteger echecsRestants = new AtomicInteger(args.length > 1 ? Integer.parseInt(args[1]) : 0);

        HttpServer serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 9000), 0);
        serveur.createContext("/webhook", echange -> {
            String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String horodatage = String.valueOf(echange.getRequestHeaders().getFirst("X-Webhook-Timestamp"));
            String recue = String.valueOf(echange.getRequestHeaders().getFirst("X-Webhook-Signature"));
            String attendue = signer(secret, horodatage, corps);
            boolean valide = MessageDigest.isEqual(
                    attendue.getBytes(StandardCharsets.UTF_8), recue.getBytes(StandardCharsets.UTF_8));

            int code = echecsRestants.getAndUpdate(n -> n > 0 ? n - 1 : 0) > 0 ? 500 : 200;

            System.out.println("==== " + LocalTime.now().truncatedTo(ChronoUnit.SECONDS) + " webhook recu ====");
            System.out.println("Signature : " + (valide ? "VALIDE" : "INVALIDE") + "  (" + recue + ")");
            System.out.println("Horodatage : " + horodatage);
            System.out.println("Corps : " + corps);
            System.out.println("Reponse renvoyee : " + code + (code == 500 ? "  (echec simule)" : ""));
            System.out.println();

            echange.sendResponseHeaders(code, -1);
            echange.close();
        });
        serveur.start();
        System.out.println("En attente de webhooks sur http://127.0.0.1:9000/webhook (secret = " + secret + ")");
    }

    private static String signer(String secret, String horodatage, String corps) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] empreinte = mac.doFinal((horodatage + "." + corps).getBytes(StandardCharsets.UTF_8));
            return "sha256=" + HexFormat.of().formatHex(empreinte);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Signature impossible", e);
        }
    }
}