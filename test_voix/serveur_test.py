# Test de voix off Kokoro sur le serveur (aucune clé, aucun secret).
# Génère des fichiers WAV à écouter : voix française ff_siwis + deux voix anglaises pour comparer.
# Usage : python3 serveur_test.py
from kokoro import KPipeline
import soundfile as sf

TEXTE = "Affiche ultra réaliste. Créez votre visuel en quelques secondes, depuis votre téléphone."
VOIX = [("ff_siwis", "f"), ("af_heart", "a"), ("bf_emma", "b")]  # (voix, code de langue)

for voix, code in VOIX:
    pipeline = KPipeline(lang_code=code)
    morceaux = []
    for _, _, audio in pipeline(TEXTE, voice=voix, speed=1):
        morceaux.append(audio)
    import numpy as np
    sf.write(f"test_{voix}.wav", np.concatenate(morceaux), 24000)
    print("Fichier créé :", f"test_{voix}.wav")
