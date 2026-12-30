package com.winlator.container;

/**
 * Catálogo de argumentos de lanzamiento (los que se le pasan al .exe del juego), con qué hace cada uno
 * y cuándo usarlo. Es la MISMA lista que usan el menú "+" de Ajustes del acceso directo, la guía completa
 * y la autoconfiguración (AutoConfig), para que el usuario y el sistema usen siempre la misma información.
 */
public abstract class LaunchArgsCatalog {
    public enum Engine { UNITY, UNREAL, SOURCE, GENERIC }

    public static class Arg {
        public final String flag;
        public final String titleEs, titleEn;
        public final String descEs, descEn;
        public final Engine[] engines;

        public Arg(String flag, String titleEs, String titleEn, String descEs, String descEn, Engine... engines) {
            this.flag = flag;
            this.titleEs = titleEs;
            this.titleEn = titleEn;
            this.descEs = descEs;
            this.descEn = descEn;
            this.engines = engines;
        }
    }

    public static final Arg[] ALL = {
        new Arg("-force-d3d11", "Forzar Direct3D 11", "Force Direct3D 11",
            "Obliga al juego a usar Direct3D 11 en vez de elegir él solo. En Windroid esto pasa por DXVK, que lo traduce a Vulkan. Útil cuando el juego arranca en una API que rinde peor por defecto.",
            "Forces the game to use Direct3D 11 instead of picking automatically. In Windroid this goes through DXVK (translated to Vulkan). Useful when the game defaults to a slower API.",
            Engine.UNITY, Engine.GENERIC),
        new Arg("-force-d3d11-singlethreaded", "Direct3D 11 en un solo hilo", "Direct3D 11 single-threaded",
            "Como el anterior, pero evita que el juego reparta el renderizado en varios hilos. A veces arregla parpadeos o cuelgues en juegos de Unity viejos, a cambio de algo de rendimiento.",
            "Same as above, but stops the game from spreading rendering across threads. Sometimes fixes flicker or hangs in older Unity games, at some cost to performance.",
            Engine.UNITY),
        new Arg("-force-d3d9", "Forzar Direct3D 9", "Force Direct3D 9",
            "Obliga a usar Direct3D 9 (vía DXVK). Suele ser la opción con más compatibilidad y menos consumo en juegos antiguos o con gráficos simples.",
            "Forces Direct3D 9 (via DXVK). Usually the most compatible and lightest option for old or simple-graphics games.",
            Engine.UNITY, Engine.GENERIC),
        new Arg("-force-dx9", "Forzar DX9 (alternativa)", "Force DX9 (alternate)",
            "Variante del flag anterior que usan algunos juegos de Unity. Si -force-d3d9 no hace nada, prueba este.",
            "Alternate form of the flag above used by some Unity games. If -force-d3d9 does nothing, try this one.",
            Engine.UNITY),
        new Arg("-force-vulkan", "Forzar Vulkan", "Force Vulkan",
            "Obliga al juego a usar Vulkan directamente, sin pasar por DXVK. Solo sirve si el juego de verdad lleva un renderizador Vulkan; si no, no hace nada.",
            "Forces the game to use Vulkan directly, skipping DXVK. Only works if the game actually ships a Vulkan renderer; otherwise it does nothing.",
            Engine.UNITY),
        new Arg("-force-glcore", "Forzar OpenGL moderno", "Force modern OpenGL",
            "Usa OpenGL en vez de Direct3D o Vulkan. En Snapdragon pasa por Zink. Es la opción más lenta normalmente; pruébala solo si las demás fallan.",
            "Uses OpenGL instead of Direct3D or Vulkan. On Snapdragon this goes through Zink. Usually the slowest option; try it only if the others fail.",
            Engine.UNITY),
        new Arg("-force-gfx-direct", "Sin hilo gráfico aparte", "No separate render thread",
            "Desactiva el hilo de render separado de Unity. Arregla congelados y pantallas negras al arrancar en bastantes juegos hechos con Unity.",
            "Disables Unity's separate render thread. Fixes freezes and black screens on startup in many Unity-made games.",
            Engine.UNITY),
        new Arg("-popupwindow", "Ventana sin bordes", "Borderless window",
            "Abre el juego en una ventana sin bordes en vez de pantalla completa real. Ayuda quitar tirones al cambiar de ventana en el escritorio.",
            "Opens the game in a borderless window instead of true fullscreen. Helps avoid stutter when switching windows on the desktop.",
            Engine.UNITY),
        new Arg("-window-mode exclusive", "Pantalla completa exclusiva", "Exclusive fullscreen",
            "Pide pantalla completa exclusiva (el juego controla la pantalla entero). A veces da más FPS que el modo ventana sin bordes.",
            "Requests exclusive fullscreen (the game takes over the whole screen). Sometimes gives more FPS than borderless windowed mode.",
            Engine.UNITY),
        new Arg("/d3d9", "Direct3D 9 (motor Unreal)", "Direct3D 9 (Unreal engine)",
            "Equivalente a -force-d3d9 pero para juegos hechos con Unreal Engine 3/4 antiguos.",
            "Equivalent to -force-d3d9 but for games made with older Unreal Engine 3/4.",
            Engine.UNREAL),
        new Arg("-dx11", "Direct3D 11 (motor Unreal)", "Direct3D 11 (Unreal engine)",
            "Fuerza Direct3D 11 en juegos de Unreal Engine. Es el equilibrio habitual entre compatibilidad y rendimiento en ese motor.",
            "Forces Direct3D 11 on Unreal Engine games. The usual balance of compatibility and performance for that engine.",
            Engine.UNREAL),
        new Arg("-sm4", "Shaders de nivel 4 (más compatibles)", "Shader Model 4 (more compatible)",
            "Baja la calidad de los shaders de Unreal a un nivel más simple. Sirve cuando el juego no abre por un error de shaders o de GPU no soportada.",
            "Lowers Unreal's shader quality to a simpler level. Useful when the game fails to open due to a shader or unsupported-GPU error.",
            Engine.UNREAL),
        new Arg("-novid", "Saltar vídeos de inicio", "Skip intro videos",
            "Se salta los vídeos de las marcas al abrir (motor Source: Half-Life 2, CS, Left 4 Dead...). Arranca más rápido y evita algún cuelgue en esos vídeos.",
            "Skips the intro/logo videos on startup (Source engine: Half-Life 2, CS, Left 4 Dead...). Starts faster and avoids some hangs during those videos.",
            Engine.SOURCE),
        new Arg("-windowed", "Modo ventana", "Windowed mode",
            "Abre el juego en una ventana en vez de pantalla completa (motor Source). Útil para probar que arranca antes de forzar pantalla completa.",
            "Opens the game in a window instead of fullscreen (Source engine). Useful to confirm it launches before forcing fullscreen.",
            Engine.SOURCE),
        new Arg("-noborder", "Quitar bordes de ventana", "Remove window border",
            "Combinado con -windowed, quita el marco de la ventana para que se vea como pantalla completa sin serlo.",
            "Combined with -windowed, removes the window frame so it looks like fullscreen without being it.",
            Engine.SOURCE),
        new Arg("-nojoy", "Desactivar mando por software", "Disable software joystick",
            "Apaga el soporte de mando propio del juego (motor Source), útil si el mando va mal o se mueve solo la cámara.",
            "Turns off the game's own joystick support (Source engine), useful if the controller behaves badly or the camera drifts on its own.",
            Engine.SOURCE),
        new Arg("-screen-width 1280", "Ancho de pantalla interno", "Internal screen width",
            "Pide a Unity que renderice a esta anchura en vez de a la resolución completa. Bajarla (960, 854...) gana FPS a cambio de nitidez.",
            "Tells Unity to render at this width instead of full resolution. Lowering it (960, 854...) trades sharpness for FPS.",
            Engine.UNITY),
        new Arg("-screen-height 720", "Alto de pantalla interno", "Internal screen height",
            "Igual que el ancho, pero de alto. Se usa junto a -screen-width para bajar la resolución interna del juego.",
            "Same as width, but for height. Used together with -screen-width to lower the game's internal resolution.",
            Engine.UNITY),
        new Arg("-screen-fullscreen 0", "Forzar modo ventana", "Force windowed mode",
            "Arranca el juego en ventana en vez de pantalla completa. Útil para comprobar que un juego abre antes de tocar nada más.",
            "Starts the game windowed instead of fullscreen. Useful to confirm a game launches before touching anything else.",
            Engine.UNITY),
        new Arg("-force-feature-level-10-0", "Nivel de shaders más bajo (DX11)", "Lower shader feature level (DX11)",
            "Pide a Direct3D 11 el nivel de funciones 10.0, más simple. Arregla juegos que no abren por falta de alguna función gráfica avanzada, a cambio de efectos más pobres.",
            "Asks Direct3D 11 for feature level 10.0, a simpler one. Fixes games that fail to launch due to a missing advanced graphics feature, at the cost of simpler effects.",
            Engine.UNITY),
        new Arg("-nolog", "Sin archivo de registro", "No log file",
            "El juego no escribe su archivo de registro en disco. Ahorra algo de entrada/salida, útil si el almacenamiento va lento.",
            "The game doesn't write its log file to disk. Saves a bit of disk I/O, useful if storage is slow.",
            Engine.UNITY, Engine.GENERIC),
        new Arg("-ResX=1280", "Resolución horizontal (Unreal)", "Horizontal resolution (Unreal)",
            "Fuerza el ancho de renderizado en juegos de Unreal Engine. Bájalo para ganar FPS en equipos más justos.",
            "Forces the render width in Unreal Engine games. Lower it to gain FPS on tighter hardware.",
            Engine.UNREAL),
        new Arg("-ResY=720", "Resolución vertical (Unreal)", "Vertical resolution (Unreal)",
            "Fuerza el alto de renderizado en Unreal Engine. Se usa junto a -ResX.",
            "Forces the render height in Unreal Engine. Used together with -ResX.",
            Engine.UNREAL),
        new Arg("-onethread", "Un solo hilo de render (Unreal)", "Single render thread (Unreal)",
            "Desactiva el hilo de render separado de Unreal Engine. Arregla cuelgues o tirones raros en algunos juegos, a cambio de algo de rendimiento.",
            "Disables Unreal Engine's separate render thread. Fixes hangs or odd stutter in some games, at some cost to performance.",
            Engine.UNREAL),
        new Arg("-high", "Prioridad alta del proceso", "High process priority",
            "Pide al sistema más prioridad de CPU para el juego (motor Source). Puede ayudar si el rendimiento es irregular.",
            "Asks the system for more CPU priority for the game (Source engine). Can help if performance is inconsistent.",
            Engine.SOURCE),
        new Arg("-heapsize 1048576", "Memoria reservada del motor", "Engine reserved memory",
            "Fija cuánta memoria (en KB) reserva el motor Source de entrada. Subirla puede evitar tirones por falta de memoria en mapas grandes.",
            "Sets how much memory (in KB) the Source engine reserves upfront. Raising it can avoid stutter from low memory on large maps.",
            Engine.SOURCE),
        new Arg("+fps_max 0", "Quitar límite de FPS", "Remove FPS cap",
            "Opción de consola de Source que quita el límite de fotogramas por segundo. Útil para ver el FPS real que da el dispositivo.",
            "Source console option that removes the frames-per-second cap. Useful to see the real FPS the device can reach.",
            Engine.SOURCE),
        new Arg("+mat_queue_mode 2", "Renderizado en varios núcleos", "Multi-core rendering",
            "Opción de consola de Source que activa el renderizado en varios hilos de CPU. En un móvil con varios núcleos puede dar más FPS.",
            "Source console option that enables rendering across several CPU threads. On a multi-core phone this can mean more FPS.",
            Engine.SOURCE),
    };

    public static Arg[] forEngine(Engine engine) {
        java.util.ArrayList<Arg> result = new java.util.ArrayList<>();
        for (Arg arg : ALL) {
            for (Engine e : arg.engines) if (e == engine || engine == Engine.GENERIC) { result.add(arg); break; }
        }
        return result.toArray(new Arg[0]);
    }

    /** Guía completa en HTML, agrupada por motor, para mostrarla en un diálogo o pantalla. */
    public static String buildGuideHtml(boolean spanish) {
        StringBuilder html = new StringBuilder();
        String[] headers = spanish
            ? new String[]{"Unity", "Unreal Engine", "Source (Valve)"}
            : new String[]{"Unity", "Unreal Engine", "Source (Valve)"};
        Engine[] groups = {Engine.UNITY, Engine.UNREAL, Engine.SOURCE};
        for (int g = 0; g < groups.length; g++) {
            html.append("<b>").append(headers[g]).append("</b><br/>");
            for (Arg arg : ALL) {
                boolean matches = false;
                for (Engine e : arg.engines) if (e == groups[g]) matches = true;
                if (!matches) continue;
                html.append("<br/><i>").append(arg.flag).append("</i> — ")
                    .append(spanish ? arg.titleEs : arg.titleEn).append("<br/>")
                    .append(spanish ? arg.descEs : arg.descEn).append("<br/>");
            }
            html.append("<br/>");
        }
        return html.toString();
    }
}
