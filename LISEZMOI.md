# Radio Breslev Côte d’Ivoire — application Android 4.0 (native)

Application 100 % native, écrite en **Kotlin + Jetpack Compose**, sans WebView.
Elle remplace l’application WebView 81 (`ci.breslev.radio`) : même identifiant, numéro de version plus grand (23000).

La radio et les chants sont joués par un service Android (Media3) : écoute en arrière-plan, notification et écran verrouillé, Bluetooth, reconnexion automatique, minuteur avec fondu, égaliseur.

## Contenu

| Onglet | Contenu |
|---|---|
| Direct | Le direct RadioKing (pochette 3D, titre en cours, minuteur, égaliseur, j’aime, partage), titres passés à l’antenne, **la musique de la radio**, la parasha et les horaires du Chabbat de la semaine |
| Prier | Date hébraïque, horaires du jour, **Sidour complet mot à mot**, **Tikoun Haklali**, Tehilim, bénédictions, horaires et Chabbat, calendrier juif, vie juive au quotidien |
| Étudier | Études du jour (Sefaria, Beth HaMidrash), recherche, étagère de Rabbi Na’hman, **bibliothèque hors ligne**, **les 13 contes expliqués** |
| Livres | **Bibliothèque sans Internet** (Torah avec Rachi, Tehilim, Prophètes, Écrits, Michna, sidour), catalogue en ligne, « Ma bibliothèque » |
| Plus | Rubriques (musique, jeux, Rabbi Na’hman, vie juive, bibliothèque, calendrier, mes notes, émissions), dons, communauté, partage, réglages |

### Rubriques reprises de l’application WebView

Les données de l’application d’origine sont livrées dans l’APK (dossier `app/src/main/assets`) et s’ouvrent **sans Internet** :

- **Sidour** (`assets/sidour`) : 165 prières des offices et 24 prières et bénédictions, mot à mot (hébreu, phonétique séfarade, français), rites séfarade et achkénaze.
- **Bibliothèque** (`assets/biblio`) : 54 parachiot en 7 montées avec Rachi et la haftara, 21 livres des Prophètes, 13 des Écrits, les 63 traités de la Michna, le sidour intégral par rite, 24 prières. Traduction française de la Bible du Rabbinat (domaine public).
- **Musique** (`assets/data/musique.json`, `assets/musique`) : 65 chants de David Ben Avraham avec leurs pochettes ; la lecture se fait depuis le serveur de musique de la radio.
- **Calendrier** (`assets/data/fetes.json`, `parasha.json`, `villes.json`) : fêtes de 2025 à 2032 (diaspora), parasha de chaque Chabbat jusqu’en 2042, enseignements de Breslev ; horaires calculés par la position du soleil (formules de la NOAA) pour 23 villes. Heures indicatives.
- **Jeux** (`assets/data/jeux.json`) : 419 questions en 6 thèmes, l’Alef-Beth et les voyelles.
- **Rabbi Na’hman** (`contes.json`), **vie juive** (`vie.json`), citations et émissions (`core.json`), **Tikoun Haklali** (`tikoun.json`).

Pas encore repris : l’assistant, l’écriture à la radio (compte Google), la question au Rav, le réveil radio, le podomètre et les rappels de prière.

### Traduction Google

Les textes Sefaria sont traduits dans la langue choisie (français, anglais, hébreu, allemand, espagnol, portugais, russe, arabe ou italien).

- **Sans clé** : Google ML Kit, sur le téléphone (environ 30 Mo par langue, téléchargés une fois).
- **Avec une clé Google Cloud Translation** : secret `GOOGLE_TRANSLATE_KEY` dans GitHub (Settings > Secrets and variables > Actions).

## Fabrication de l’APK

À chaque envoi sur `main`, GitHub Actions compile l’APK et le publie dans les **Releases** du dépôt. Les branches `natif-*` sont compilées pour vérification, sans publication.

### Signer avec la clé de l’application d’origine

Pour que la version native s’installe **par-dessus l’application WebView** (mise à jour, sans désinstaller), elle doit être signée avec la même clé que la version 81 (certificat « Radio Breslev Cote d’Ivoire »). Ajoutez dans GitHub (Settings > Secrets and variables > Actions > New repository secret) :

1. `KEYSTORE_BASE64` : le fichier `.jks` encodé en base64 (`base64 -w0 radio-breslev-ci.jks`).
2. `KEYSTORE_PASSWORD` : le mot de passe du fichier.
3. `KEY_ALIAS` (si l’alias n’est pas `radiobreslevci`) et `KEY_PASSWORD` (si le mot de passe de la clé est différent).

Sans ces secrets, l’APK est signé avec une clé de test (gardée d’une compilation à l’autre) : il faut alors désinstaller l’application WebView avant d’installer la version native.
