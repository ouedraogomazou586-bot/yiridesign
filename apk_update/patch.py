p = "app/src/main/java/bf/yiridesign/app/MainActivity.java"
s = open(p, encoding="utf-8").read()
if "ApkUpdatePlugin" not in s:
    if "registerPlugin(DocScannerPlugin.class);" in s:
        s = s.replace("registerPlugin(DocScannerPlugin.class);", "registerPlugin(DocScannerPlugin.class);\n    registerPlugin(ApkUpdatePlugin.class);", 1)
    elif "super.onCreate(savedInstanceState);" in s:
        s = s.replace("super.onCreate(savedInstanceState);", "registerPlugin(ApkUpdatePlugin.class);\n    super.onCreate(savedInstanceState);", 1)
    else:
        s = """package bf.yiridesign.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(Bundle savedInstanceState) {
    registerPlugin(ApkUpdatePlugin.class);
    super.onCreate(savedInstanceState);
  }
}
"""
    open(p, "w", encoding="utf-8").write(s)
t = open("app/src/main/AndroidManifest.xml", encoding="utf-8").read()
ligne = '<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />'
if ligne not in t:
    t = t.replace("<application", ligne + "\n    <application", 1)
    open("app/src/main/AndroidManifest.xml", "w", encoding="utf-8").write(t)
print("mise à jour automatique ajoutée")
