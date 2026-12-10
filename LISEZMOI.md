# Radio Breslev Côte d’Ivoire — application Android 3.0 (native)

Application 100 % native, écrite en **Kotlin + Jetpack Compose**, sans WebView.
La radio est jouée par un service Android (Media3). Il gère :

- l’écoute en arrière-plan, la notification et l’écran verrouillé ;
- le Bluetooth ;
- la reconnexion automatique ;
- le minuteur avec fondu ;
- l’égaliseur.

## Contenu

| Onglet | Contenu |
|---|---|
| Direct | Pochette 3D envoyée par RadioKing, titre en cours et progression, bouton 3D, minuteur, j’aime, égaliseur, partage, titres passés à l’antenne (pochettes RadioKing, carrousel 3D), groupe WhatsApp, TikTok, don |
| Étudier | Date hébraïque, recherche de livres et de passages, études du jour sur Beth HaMidrash, programme du jour Sefaria en cartes, étagère 3D de Rabbi Na’hman, reprise de lecture |
| Bibliothèque | Beth HaMidrash (bethamidrash.org), catalogue de 11 catégories (environ 130 livres), « Ma bibliothèque » (marque-pages, historique, titres aimés) |
| Plus | Dons, communauté, envoi de l’application, réglages (langue de traduction, traduction automatique, taille et affichage du texte), à propos |

### Traduction Google

Les textes sont traduits dans la langue choisie : français, anglais, hébreu, allemand, espagnol, portugais, russe, arabe ou italien.

- **Sans clé** : traduction Google ML Kit, faite sur le téléphone. Elle est gratuite et le modèle de chaque langue (environ 30 Mo) se télécharge une seule fois.
- **Avec une clé Google Cloud Translation** : ajoutez le secret `GOOGLE_TRANSLATE_KEY` dans GitHub (Settings > Secrets and variables > Actions). Les traductions se font alors en ligne, en meilleure qualité.

## Fabrication de l’APK

À chaque envoi sur la branche `main`, GitHub Actions compile l’APK et le publie dans les **Releases** du dépôt.

### Signer avec votre clé

Pour que les mises à jour s’installent sans désinstaller l’application, ajoutez deux secrets dans GitHub :

1. Ouvrez Settings > Secrets and variables > Actions > New repository secret.
2. Créez `KEYSTORE_BASE64` : le fichier `radio-breslev-ci.jks` encodé en base64.
3. Créez `KEYSTORE_PASSWORD` : son mot de passe.

Sans ces secrets, l’APK est signé avec une clé de test.
