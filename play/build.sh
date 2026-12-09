#!/bin/sh
# Fabrique le dossier play/www : le site + le marqueur « version Play ».
# Utilisation : sh play/build.sh [ID_BLOC_PUB_RECOMPENSE]
# Pour garder l'hymne et l'invocation (droits obtenus) : SONS_OK=1 sh play/build.sh ...
# Exemple     : sh play/build.sh ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY
cd "$(dirname "$0")/.." || exit 1
AD="$1"
OUT=play/www
rm -rf "$OUT" && mkdir -p "$OUT"
# Fichiers du site (sans l'APK ni les dossiers de test)
cp index.html sw.js manifest.webmanifest ui-img.js i18n*.js ic192.png ic512.png conditions.html confidentialite.html u2netp_256.bin "$OUT"/ 2>/dev/null
for d in assets lib models site; do [ -d "$d" ] && cp -r "$d" "$OUT"/; done
# Sans autorisation écrite, les deux enregistrements (hymne, Tabaski) ne sont pas dans la version Play
[ "$SONS_OK" = "1" ] || rm -f "$OUT"/assets/ditanye.mp3 "$OUT"/assets/tabaski.mp3
# Marqueur Play + bloc de pub, ajoutés tout en haut de la page
TAG='<script>window.YIRI_PLAY=true;'
[ "$SONS_OK" = "1" ] && TAG="$TAG"'window.YIRI_SONS_OK=true;'
[ -n "$AD" ] && TAG="$TAG"'window.YIRI_AD_UNIT="'"$AD"'";'
TAG="$TAG"'</script>'
python3 - "$OUT/index.html" "$TAG" <<'PY'
import sys
f,t=sys.argv[1],sys.argv[2]
s=open(f,encoding="utf8").read()
assert "<head>" in s
open(f,"w",encoding="utf8").write(s.replace("<head>","<head>"+t,1))
PY
grep -c "YIRI_PLAY=true" "$OUT/index.html" >/dev/null && echo "OK : $OUT prêt (marqueur Play ajouté)." || echo "ERREUR : marqueur absent"
du -sh "$OUT" | cut -f1
