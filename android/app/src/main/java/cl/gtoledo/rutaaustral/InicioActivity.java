package cl.gtoledo.rutaaustral;

import android.content.Intent;
import android.net.Uri;

import com.google.androidbrowserhelper.trusted.LauncherActivity;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Abre la app web. Si llega un lugar compartido (Google Maps, WhatsApp, Chrome),
 * lo pasa en la dirección como ?title=…&text=… para que la web abra "Nuevo lugar".
 *
 * Google Maps comparte un link corto (maps.app.goo.gl) sin coordenadas, y la web no
 * puede abrirlo por restricciones del navegador. Aquí sí: se sigue el link y se sacan
 * las coordenadas reales del lugar, que viajan a la web como ?geo=lat,lng.
 */
public class InicioActivity extends LauncherActivity {
    private static final Pattern URL_RE = Pattern.compile("https?://\\S+");
    private static final Pattern[] COORD_RE = {
        Pattern.compile("!3d(-?\\d+\\.\\d+)!4d(-?\\d+\\.\\d+)"),
        Pattern.compile("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)"),
        Pattern.compile("[?&](?:q|ll|query|center)=(-?\\d+\\.\\d+)(?:,|%2C)(-?\\d+\\.\\d+)"),
        Pattern.compile("center=(-?\\d+\\.\\d+)%2C(-?\\d+\\.\\d+)")
    };

    @Override
    protected Uri getLaunchingUrl() {
        Uri base = super.getLaunchingUrl();
        Intent in = getIntent();
        if (in == null || !Intent.ACTION_SEND.equals(in.getAction())) return base;
        CharSequence texto = in.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String titulo = in.getStringExtra(Intent.EXTRA_SUBJECT);
        if (titulo == null) titulo = in.getStringExtra(Intent.EXTRA_TITLE);
        if (texto == null && titulo == null) return base;
        Uri.Builder b = Uri.parse(getString(R.string.app_url)).buildUpon().clearQuery();
        if (titulo != null) b.appendQueryParameter("title", titulo);
        if (texto != null) {
            b.appendQueryParameter("text", texto.toString());
            String geo = resolverConLimite(texto.toString(), 5000);
            if (geo != null) b.appendQueryParameter("geo", geo);
        }
        b.appendQueryParameter("v", String.valueOf(System.currentTimeMillis()));
        return b.build();
    }

    /** Busca coordenadas en un hilo aparte (la red no puede usarse en el hilo principal), con tiempo máximo. */
    private String resolverConLimite(final String texto, long ms) {
        final String[] out = { null };
        Thread t = new Thread(() -> {
            try { out[0] = resolver(texto); } catch (Throwable ignored) { }
        });
        t.start();
        try { t.join(ms); } catch (InterruptedException ignored) { }
        return out[0];
    }

    private String resolver(String texto) throws Exception {
        String c = coords(texto);
        if (c != null) return c;
        Matcher m = URL_RE.matcher(texto);
        if (!m.find()) return null;
        String url = m.group();
        if (!url.matches("(?i)https?://([a-z0-9-]+\\.)*(goo\\.gl|google\\.[a-z.]+|maps\\.app\\.goo\\.gl)/.*")) return null;
        // Seguir redirecciones a mano: muchas veces la coordenada ya viene en la dirección final
        for (int i = 0; i < 6; i++) {
            HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
            con.setInstanceFollowRedirects(false);
            con.setConnectTimeout(2500);
            con.setReadTimeout(2500);
            con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Mobile Safari/537.36");
            con.setRequestProperty("Accept-Language", "es-CL,es");
            int code = con.getResponseCode();
            String loc = con.getHeaderField("Location");
            if (code >= 300 && code < 400 && loc != null) {
                url = new URL(new URL(url), loc).toString();
                c = coords(URLDecoder.decode(url, "UTF-8"));
                con.disconnect();
                if (c != null) return c;
                continue;
            }
            // Página final: Google incluye el centro del lugar en la imagen de vista previa (og:image)
            if (code == 200) {
                InputStream is = con.getInputStream();
                byte[] buf = new byte[400_000];
                int n = 0, r;
                while (n < buf.length && (r = is.read(buf, n, buf.length - n)) > 0) n += r;
                is.close();
                con.disconnect();
                return coords(new String(buf, 0, n, "UTF-8"));
            }
            con.disconnect();
            return null;
        }
        return null;
    }

    private static String coords(String s) {
        for (Pattern p : COORD_RE) {
            Matcher m = p.matcher(s);
            if (m.find()) {
                double a = Double.parseDouble(m.group(1)), b = Double.parseDouble(m.group(2));
                if (Math.abs(a) <= 90 && Math.abs(b) <= 180 && !(a == 0 && b == 0)) return a + "," + b;
            }
        }
        return null;
    }
}
