\# Décision : outbox dans MongoDB avec transaction



\## Problème

Quand un modèle est soumis, il faut le sauvegarder ET prévenir les autres services via Kafka. Un plantage entre les deux perdrait l'événement ou en enverrait un faux.



\## Décision

On écrit le modèle et ses événements dans MongoDB, dans une seule transaction (collection `outbox`). Un relais publie ensuite les événements dans Kafka et les marque « ENVOYE ».



\## Conséquences

\- MongoDB doit tourner en replica set (nécessaire pour les transactions).

\- Un événement peut être publié deux fois (plantage du relais avant le marquage) : les consommateurs doivent ignorer les doublons grâce à l'`eventId`.

