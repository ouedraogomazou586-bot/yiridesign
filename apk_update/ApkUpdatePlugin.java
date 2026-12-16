package bf.yiridesign.app;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/* Mise à jour de l'APK depuis l'application : téléchargement + installation (APK seulement, jamais dans la version Play). */
@CapacitorPlugin(name = "ApkUpdate")
public class ApkUpdatePlugin extends Plugin {
  private static final String ACT = "bf.yiridesign.app.APK_INSTALL_RESULT";
  private volatile boolean busy = false;
  private BroadcastReceiver rec;

  @PluginMethod
  public void canInstall(PluginCall call) {
    boolean ok = true;
    if (Build.VERSION.SDK_INT >= 26) {
      ok = getContext().getPackageManager().canRequestPackageInstalls();
    }
    JSObject o = new JSObject();
    o.put("ok", ok);
    call.resolve(o);
  }

  @PluginMethod
  public void openSettings(PluginCall call) {
    try {
      if (Build.VERSION.SDK_INT >= 26) {
        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getContext().getPackageName()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
      }
      call.resolve();
    } catch (Exception e) {
      call.reject(String.valueOf(e.getMessage()));
    }
  }

  private void register(Context ctx) {
    if (rec != null) return;
    rec = new BroadcastReceiver() {
      @Override
      public void onReceive(Context c, Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
          Intent conf = (Intent) i.getParcelableExtra(Intent.EXTRA_INTENT);
          if (conf != null) {
            conf.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(conf);
          }
        } else if (st != PackageInstaller.STATUS_SUCCESS) {
          busy = false;
          JSObject o = new JSObject();
          o.put("status", st);
          o.put("msg", String.valueOf(i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)));
          notifyListeners("fail", o, true);
        }
      }
    };
    IntentFilter f = new IntentFilter(ACT);
    if (Build.VERSION.SDK_INT >= 33) {
      ctx.registerReceiver(rec, f, Context.RECEIVER_NOT_EXPORTED);
    } else {
      ctx.registerReceiver(rec, f);
    }
  }

  @PluginMethod
  public void start(final PluginCall call) {
    final String url = call.getString("url");
    if (url == null || busy) {
      call.reject("busy");
      return;
    }
    busy = true;
    final Context ctx = getContext().getApplicationContext();
    register(ctx);
    new Thread(new Runnable() {
      @Override
      public void run() {
        PackageInstaller.Session s = null;
        try {
          HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
          c.setConnectTimeout(20000);
          c.setReadTimeout(30000);
          c.setInstanceFollowRedirects(true);
          int code = c.getResponseCode();
          if (code != 200) throw new Exception("http " + code);
          long total = c.getContentLengthLong();
          if (total > 0 && total < 5000000L) throw new Exception("fichier trop petit");
          PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
          PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
          if (Build.VERSION.SDK_INT >= 31) {
            p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
          }
          int id = pi.createSession(p);
          s = pi.openSession(id);
          InputStream in = c.getInputStream();
          OutputStream out = s.openWrite("yiridesign.apk", 0, total > 0 ? total : -1);
          byte[] buf = new byte[65536];
          long done = 0;
          int n;
          int last = -1;
          while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            done += n;
            if (total > 0) {
              int pc = (int) (done * 100 / total);
              if (pc != last) {
                last = pc;
                JSObject o = new JSObject();
                o.put("pct", pc);
                notifyListeners("progress", o, true);
              }
            }
          }
          s.fsync(out);
          out.close();
          in.close();
          Intent it = new Intent(ACT);
          it.setPackage(ctx.getPackageName());
          int fl = PendingIntent.FLAG_UPDATE_CURRENT;
          if (Build.VERSION.SDK_INT >= 31) fl |= PendingIntent.FLAG_MUTABLE;
          PendingIntent pend = PendingIntent.getBroadcast(ctx, id, it, fl);
          s.commit(pend.getIntentSender());
          call.resolve();
        } catch (Exception e) {
          busy = false;
          if (s != null) {
            try { s.abandon(); } catch (Exception e2) { }
          }
          call.reject(String.valueOf(e.getMessage()));
        } finally {
          if (s != null) {
            try { s.close(); } catch (Exception e3) { }
          }
        }
      }
    }).start();
  }
}
