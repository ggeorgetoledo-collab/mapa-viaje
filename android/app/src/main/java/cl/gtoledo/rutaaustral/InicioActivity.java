package cl.gtoledo.rutaaustral;

import android.content.Intent;
import android.net.Uri;

import com.google.androidbrowserhelper.trusted.LauncherActivity;

/**
 * Abre la app web. Si llega un lugar compartido (Google Maps, WhatsApp, Chrome),
 * lo pasa en la dirección como ?title=…&text=… para que la web abra "Nueva parada".
 * Se hace aquí y no con el "share target" de Chrome porque ese camino falla
 * cuando la app corre como pestaña personalizada (sin verificación de dominio).
 */
public class InicioActivity extends LauncherActivity {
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
        if (texto != null) b.appendQueryParameter("text", texto.toString());
        b.appendQueryParameter("v", String.valueOf(System.currentTimeMillis()));
        return b.build();
    }
}
