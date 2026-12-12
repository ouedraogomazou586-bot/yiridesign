# Projet Android (AAB) — YiriDesign

Ce dossier fabrique l'application Android qui sera envoyée sur Google Play.

## Avant de commencer
1. Remplacer dans `capacitor.config.json` : `appId` (identifiant du paquet, par exemple `com.tonnom.yiridesign`). Il ne peut plus être changé après la première publication.
2. Remplacer dans `package.json` : `PRECISER_VERSION` par la dernière version de `@capacitor-community/admob` (vérifier sur npm, version publiée il y a plus de 2 semaines).
3. Installer : Node.js 20 ou plus, Java 17, Android Studio (SDK Android).

## Étapes
```
cd play/capacitor
npm install
AD_UNIT="ca-app-pub-XXXX/YYYY" npm run sync   # prépare play/www puis copie dans Android
npx cap add android                             # une seule fois
npx cap sync android
```
Puis dans Android Studio (dossier `android`) :
- Créer la clé de signature : Build > Generate Signed App Bundle, puis créer un keystore. **Garder ce fichier et ses mots de passe en lieu sûr.**
- Générer l'AAB : Build > Generate Signed App Bundle > Android App Bundle > release.
- Le fichier sortant est `app/release/app-release.aab`.

## Rappels
- Ne jamais mettre les sons non autorisés (`SONS_OK` reste vide).
- Le bloc publicitaire doit être récompensé et créé dans AdMob.
- Tester l'AAB sur un vrai téléphone avant l'envoi sur Google Play.
