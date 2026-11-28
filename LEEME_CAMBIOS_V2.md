# Windroid – entrega 2: app independiente de Winlator (com.windroid)

Esta entrega INCLUYE todo lo de la v1. Copia el contenido sobre la raíz de `windroid_app`, aceptando reemplazar.

## Qué cambia
- `app/build.gradle`: `applicationId 'com.windroid'` (se instala junto a Winlator).
- `tools/patch_assets.py` + `.github/workflows/build.yml`: antes de compilar, cambia la ruta
  `/data/data/com.winlator/...` por `/data/data/com.windroid/...` dentro de los assets (.tzst).
  Los dos nombres miden 12 caracteres, así que el cambio es byte a byte y no rompe nada.
- `app/src/main/cpp/{gladiorenderer,vortekrenderer,winlator}/include/*.h`: rutas del código nativo.
- `core/PathPatcher.java` + `TarCompressorUtils.java` + `GeneralComponents.java` + `WineInstaller.java`:
  los Wine/Box64/drivers que instales después desde archivos externos también se parchean al extraerlos.
- `AppUtils.java`, `FileUtils.java`, `AndroidManifest.xml`: almacenamiento interno y FileProvider usan el paquete nuevo.
- Carpetas visibles `Download/Windroid/...` y `Documents/Windroid/...` (no se mezclan con las de Winlator).

Nota GPL: se mantienen la licencia y los créditos de Winlator.
