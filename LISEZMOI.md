# Radio Breslev Côte d’Ivoire — application Android 2.0

Une application native : la radio est jouée par un service Android (Media3) et l’interface est une page intégrée à l’APK (`app/src/main/assets/www/index.html`).

Le service gère :

- la notification de lecture ;
- l’écran verrouillé ;
- le casque et le Bluetooth ;
- la reconnexion automatique quand Internet revient ;
- le minuteur de sommeil avec fondu ;
- l’égaliseur.

## Ce que contient l’application

| Onglet | Contenu |
|---|---|
| Direct | Le direct RadioKing, le titre en cours avec sa pochette et sa progression, les titres passés, le minuteur, le partage, le groupe WhatsApp, TikTok et les dons |
| Étudier | La date hébraïque, la recherche d’un passage, les études du jour de **bethamidrash.org**, le programme du jour (Paracha, Daf Yomi, Michna…) et l’étagère de Rabbi Na’hman |
| Bibliothèque | **Beth HaMidrash** (bethamidrash.org), « Ma bibliothèque » (marque-pages, historique, titres aimés) et les livres lisibles dans l’application : Torah, Prophètes, Écrits, Michna, Talmud, Halakha et Breslev |
| Plus | Les dons (Chariow et WhatsApp), la communauté, l’envoi de l’application par WhatsApp, les réglages (thème, taille du texte, affichage) et la page À propos |

Les textes viennent de l’API publique de Sefaria (`https://www.sefaria.org/api/`), qui ne demande pas de clé. Chaque texte s’affiche en hébreu, avec la traduction française quand elle existe et l’anglaise sinon. La version et la licence sont indiquées sous chaque texte.

## Adresses branchées (reprises de la version 126)

| Usage | Adresse |
|---|---|
| Flux du direct | `https://api.radioking.io/radio/930386/listen.m3u` |
| Titre en cours | `https://api.radioking.io/widget/radio/breslev-cote-divoire/track/current` |
| Site | `https://radiobreslevci.com` |
| Dons | `https://vmlzuqaj.mychariow.shop/prd_86hlxxcx` |
| WhatsApp | `https://wa.me/2250708278001` et le groupe `https://chat.whatsapp.com/IlaAc0lvQWg5Kj7YsJW7nT` |
| TikTok | `https://www.tiktok.com/@david_ben_avraham_225` |
| Bibliothèque | `https://bethamidrash.org/` |

Pour les modifier :

- flux et API : `app/src/main/java/ci/radiobreslev/app/Config.java` et l’objet `API` en haut du script de `index.html` ;
- liens et textes : directement dans `index.html` ;
- liste des livres : le tableau `CATS` de `index.html`.

## Construire l’APK

**Avec Android Studio :**

1. Ouvrir le dossier du projet (Fichier > Ouvrir).
2. Attendre la synchronisation de Gradle.
3. Lancer **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.

**Avec GitHub :**

1. Déposer le projet dans un dépôt.
2. Lancer l’action « Construire l’APK » (`.github/workflows/apk.yml`).
3. Télécharger l’APK dans les artefacts de l’action.

## Signature et mise à jour

- Le nom de paquet reste `ci.radiobreslev.cotedivoire` et la version passe à 127. L’application remplace donc la 126.
- Pour une mise à jour **sans désinstaller**, l’APK doit être signé avec la même clé que la version 126. Créez `keystore.properties` à la racine :

  ```
  storeFile=chemin/vers/votre-cle.jks
  storePassword=…
  keyAlias=…
  keyPassword=…
  ```

- Sans ce fichier, l’APK est signé avec une clé de test. Il faut alors désinstaller la version 126 avant d’installer la 2.0.

## Différences avec la version 126

- L’interface est entièrement refaite : quatre onglets, un mini-lecteur et un lecteur plein écran.
- La partie étude est nouvelle : Sefaria et Beth HaMidrash.
- La diffusion Chromecast et les cartes d’invitation clignotantes ont été retirées.
- Le groupe WhatsApp et TikTok restent accessibles depuis les onglets Direct et Plus.
