# Windroid v23 (acumulativa: incluye v1 a v22)
ACTUALIZA ENCIMA de la v22 (versionCode 114).

## Corrige "Buscar juegos y programas" (no servía)
Tenía 3 fallos reales:
- El acceso directo se creaba con un formato de ruta que la app no sabe leer, así que el juego no llegaba a abrir.
- El nombre mostrado salía del nombre del archivo (con un sufijo al azar), por eso aparecía "iexplore-b1d09b" en vez del nombre real.
- Encontraba utilidades que ya trae Windows (reproductor, WordPad, Internet Explorer...), que no son juegos.
Ahora genera la ruta en el formato correcto, usa el nombre limpio, e ignora esas utilidades del sistema.

## Drivers
- "Actualizar componentes" ahora abre el contenedor correcto (antes abría Ajustes de la app, que no es donde están DXVK/VKD3D/Turnip/Box64).
- Mini-guía: dice dónde queda cada Visual C++ descargado y que se instala con el botón ⤓ del menú de inicio, dentro del contenedor.
- Nueva sección "Versión de Wine": dice que Windroid usa Wine 10.10 y cómo instalar otra versión manualmente.

## Argumentos de lanzamiento
13 nuevos, pensados para ajustar rendimiento: resolución interna de Unity (-screen-width/height), nivel de shaders más simple, resolución de Unreal (-ResX/-ResY), un solo hilo de render, y para Source: -high, -heapsize, +fps_max 0, +mat_queue_mode 2 (varios núcleos).
