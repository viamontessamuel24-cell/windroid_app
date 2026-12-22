# Windroid v21 (acumulativa: incluye v1 a v20)
ACTUALIZA ENCIMA de la v20 (versionCode 112).
- Más argumentos de lanzamiento en el menú "+" de Ajustes de cada acceso directo (Unity, Unreal Engine y Source): -force-vulkan, -force-glcore, -popupwindow, -window-mode exclusive, -dx11, -sm4, -novid, -windowed, -noborder, -nojoy.
- Botón de ayuda (icono ?) junto al campo de argumentos: abre una guía completa que explica qué hace cada uno y cuándo usarlo, agrupada por motor del juego.
- La autoconfiguración ahora también detecta Unreal Engine y Source (antes solo Unity) y usa esa misma lista para elegir el argumento correcto automáticamente (-force-gfx-direct en Unity, -novid en Source).
- Todo sale de un único catálogo (LaunchArgsCatalog.java), así el usuario y la autoconfiguración siempre usan la misma información.
