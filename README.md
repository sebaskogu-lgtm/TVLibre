# FriTV

App para Android TV / Google TV (y celular) que muestra canales de **TV abierta
y señales gratuitas legales** de Argentina, México, Chile, Colombia, Estados
Unidos e Israel, organizados por país y categoría (Deportes, Noticias, etc).

## ¿De dónde salen los canales?

La app consume en tiempo real las listas del proyecto público
[iptv-org/iptv](https://github.com/iptv-org/iptv), que cataloga únicamente
streams que los propios canales ya publican abiertamente en internet (TV
abierta, señales de gobierno, canales con publicidad gratuitos, etc). No aloja
ni incluye contenido pirata ni canales de pago: si un canal reclama derechos,
se retira de la lista fuente. La app no guarda copia de nada, solo apunta al
stream en vivo del canal.

## Estructura del proyecto

```
app/src/main/java/com/sebatech/tvlibre/
  data/        -> modelo de Channel, parser de M3U, repositorio que descarga
                  las listas por país
  ui/          -> pantalla principal (Leanback, filas por país)
  player/      -> reproductor de video (ExoPlayer / Media3)
```

## Compilar el APK

### Opción A: GitHub Actions (recomendado, no necesitás instalar nada)

1. Subí este proyecto a un repositorio de GitHub (o pedime que lo suba yo).
2. El workflow `.github/workflows/build-apk.yml` ya está incluido: se dispara
   solo con cada `push` a `main`.
3. Entrá a la pestaña **Actions** del repo, abrí la corrida más reciente, y
   descargá el artefacto `TVLibre-debug-apk` → `app-debug.apk`.

### Opción B: Android Studio (en tu PC)

1. Abrí este proyecto con Android Studio (versión reciente).
2. Dejá que sincronice Gradle (va a descargar el SDK/dependencias solo).
3. `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
4. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Instalar en tu Android TV / Google TV

1. Pasá el `app-debug.apk` a un pendrive, o subilo a tu Google Drive / Dropbox.
2. En el TV, activá "Fuentes desconocidas" (Configuración > Seguridad).
3. Instalá un explorador de archivos para TV (ej: "Send Files to TV" o
   "X-plore") y abrí el APK desde ahí, o instalalo por ADB:
   ```
   adb connect <ip-del-tv>:5555
   adb install app-debug.apk
   ```

## Qué falta / próximos pasos posibles

- Agregar EPG (guía de programación) usando `iptv-org/epg`.
- Favoritos / últimos canales vistos.
- Pantalla de "canal caído, reintentando" más prolija.
- Ícono y banner definitivos (hoy son un placeholder simple).
