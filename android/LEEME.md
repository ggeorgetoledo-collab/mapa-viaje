# Ruta Austral para Android

Esta carpeta es la app Android de Ruta Austral. Es una "Trusted Web Activity", igual que Registro de Clases: se instala como app normal, con ícono y en pantalla completa, y por dentro abre la app web publicada en GitHub Pages (`https://ggeorgetoledo-collab.github.io/mapa-viaje/`) con el motor de Chrome.

Por eso:
- **Los cambios a la app web llegan solos.** Basta con actualizar `index.html` y `sw.js` en la raíz del repositorio; el APK se instala una vez.
- **Funciona todo lo de la versión web:** GPS, modo manejo, grupo en Google Drive y uso sin señal.
- **Necesita Chrome instalado** en el teléfono, aunque no sea el navegador predeterminado.

## Descargar el APK

GitHub lo compila solo cada vez que cambia algo en esta carpeta (acción **Compilar APK**, unos 5 minutos).
En la página del repositorio, entra a **Releases**, abre la versión más reciente desde el teléfono, descarga `RutaAustral.apk` e instálalo. Android pedirá permitir "instalar apps desconocidas".

Para compilarlo a mano: pestaña **Actions → Compilar APK → Run workflow**.

## Quitar la barra de dirección (opcional, una sola vez)

Sin este paso la app funciona igual, pero muestra arriba una barra delgada con la dirección. Sirve para Ruta Austral y para Registro de Clases a la vez:

1. Crea un repositorio **público** llamado exactamente `ggeorgetoledo-collab.github.io`.
2. Crea un archivo vacío llamado `.nojekyll`.
3. Crea el archivo `.well-known/assetlinks.json` con el contenido de `para-github-io/.well-known/assetlinks.json` (ya trae las dos apps).
4. Revisa que abra `https://ggeorgetoledo-collab.github.io/.well-known/assetlinks.json`, cierra la app y ábrela de nuevo.

## Archivos importantes

- `app/build.gradle`: dirección de la app (`webUrl`).
- `app/ruta.keystore`: firma fija de la app (contraseña `ruta-austral`). No la cambies, o habría que desinstalar para actualizar y rehacer `assetlinks.json`.
