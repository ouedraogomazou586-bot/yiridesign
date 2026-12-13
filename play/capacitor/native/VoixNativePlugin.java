package com.yiridesign.app;

import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.util.Locale;
import java.util.UUID;

// Voix off gratuite (version Play) : la synthèse vocale du téléphone écrit un fichier WAV.
@CapacitorPlugin(name = "VoixNative")
public class VoixNativePlugin extends Plugin {
  private TextToSpeech tts;
  private volatile boolean pret = false;

  @Override
  public void load() {
    tts = new TextToSpeech(getContext(), status -> {
      pret = (status == TextToSpeech.SUCCESS);
    });
  }

  @PluginMethod
  public void synthesize(PluginCall call) {
    String texte = call.getString("texte", "");
    if (texte == null || texte.trim().isEmpty()) {
      call.reject("texte vide");
      return;
    }
    if (!pret || tts == null) {
      call.reject("moteur vocal non prêt");
      return;
    }
    int lang = tts.setLanguage(Locale.FRENCH);
    if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
      call.reject("voix française indisponible sur ce téléphone");
      return;
    }
    final File fichier = new File(getContext().getCacheDir(), "voix_" + UUID.randomUUID() + ".wav");
    final String id = fichier.getName();
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      @Override
      public void onStart(String utteranceId) {}

      @Override
      public void onDone(String utteranceId) {
        if (!id.equals(utteranceId)) return;
        JSObject o = new JSObject();
        o.put("path", fichier.getAbsolutePath());
        call.resolve(o);
      }

      @Override
      public void onError(String utteranceId) {
        if (!id.equals(utteranceId)) return;
        call.reject("erreur de synthèse");
      }

      @Override
      public void onError(String utteranceId, int errorCode) {
        if (!id.equals(utteranceId)) return;
        call.reject("erreur de synthèse " + errorCode);
      }
    });
    int r = tts.synthesizeToFile(texte, null, fichier, id);
    if (r != TextToSpeech.SUCCESS) {
      call.reject("échec de la synthèse");
    }
  }

  @Override
  protected void handleOnDestroy() {
    if (tts != null) {
      tts.shutdown();
      tts = null;
    }
    super.handleOnDestroy();
  }
}
