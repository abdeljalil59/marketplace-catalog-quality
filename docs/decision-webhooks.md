# Décision : webhooks vers les vendeurs

## Principe
Le `notification-service` écoute `catalog.modeles.v1` et prévient chaque vendeur par un appel HTTP `POST` sur l'URL qu'il a enregistrée.

## Livraison
Une livraison est enregistrée avant tout envoi (statut `EN_ATTENTE`), puis envoyée. Elle est unique par couple (événement, vendeur), ce qui empêche un double envoi.

## Relances
Après un échec : nouvelle tentative 1 min, puis 5 min, 30 min, 2 h plus tard. Après la 5e tentative en échec, la livraison passe en `ECHEC` et n'est plus retentée.

## Signature
En-tête `sha256=<HMAC-SHA256 en hexadécimal>`, calculé avec le secret du vendeur sur `<horodatage>.<corps>`. Le vendeur recalcule la signature et compare ; l'horodatage permet de refuser un vieux message rejoué.