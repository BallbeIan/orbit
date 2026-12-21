package app.orbit.cameraisland

/**
 * Spanish for every piece of text Orbit writes itself. English text → Spanish.
 * Keys are the exact English strings in the code; templates keep their %s / %d / %% placeholders.
 * Each key may appear only once (a repeated key in mapOf silently overrides the earlier one).
 */
internal val ES: Map<String, String> = mapOf(
    // ---- Main screen: tabs, sections, banner ----
    "Look" to "Aspecto",
    "Activities" to "Actividades",
    "Behaviour" to "Funciones",
    "Setup" to "Ajustes",
    "Notifications" to "Notificaciones",
    "Peeks, chats and per-app rules" to "Avisos, chats y reglas por app",
    "Music" to "Música",
    "When the island closes after you pause" to "Cuándo se cierra la isla al pausar",
    "Calls & alarms" to "Llamadas y alarmas",
    "Answer, speaker, snooze" to "Contestar, altavoz, posponer",
    "Live activities" to "Actividades en vivo",
    "Timers, navigation, rides and downloads" to "Temporizadores, navegación, viajes y descargas",
    "Battery & charging" to "Batería y carga",
    "Charging animation and battery alerts" to "Animación de carga y alertas de batería",
    "System alerts" to "Alertas del sistema",
    "Wi-Fi, Bluetooth, volume, privacy dots" to "Wi-Fi, Bluetooth, volumen, puntos de privacidad",
    "Gestures" to "Gestos",
    "Orbit needs a permission to work" to "Orbit necesita un permiso para funcionar",
    "Set up" to "Configurar",
    "Back to %s" to "Volver a %s",
    "Switch to light mode" to "Cambiar a modo claro",
    "Switch to dark mode" to "Cambiar a modo oscuro",
    "Colour" to "Color",

    // ---- Preview card ----
    "Island" to "Isla",
    "Message" to "Mensaje",
    "Volume" to "Volumen",
    "Music, expanded" to "Música, expandida",
    "%s · tap to change" to "%s · toca para cambiar",
    "Are we still on for dinner tonight?" to "¿Sigue en pie la cena de esta noche?",
    "42 min to full" to "Carga completa en 42 min",
    "Pasta" to "Pasta",
    "Stop" to "Detener",

    // ---- Look (appearance) ----
    "Screen" to "Pantalla",
    "Editing the %s. On a foldable these settings are saved separately for each screen: fold or unfold the phone and open Orbit there to change the other screen." to
        "Editando: %s. En un plegable estos ajustes se guardan por separado para cada pantalla: pliega o despliega el teléfono y abre Isla allí para cambiar la otra pantalla.",
    "This screen" to "Esta pantalla",
    "Inner screen" to "Pantalla interior",
    "Cover screen" to "Pantalla exterior",
    "Shape" to "Forma",
    "Pill height" to "Alto de la píldora",
    "Alert and notification card height" to "Altura de la tarjeta de alertas y notificaciones",
    "Pill width" to "Ancho de la píldora",
    "Corner roundness" to "Redondez de esquinas",
    "Background" to "Fondo",
    "Opacity" to "Opacidad",
    "Outline" to "Contorno",
    "None" to "Ninguno",
    "Accent colour" to "Color de acento",
    "Glow in the accent colour" to "Brillo en el color de acento",
    "Match accent colours to the wallpaper" to "Colores de acento según el fondo de pantalla",
    "Uses your wallpaper's main colour instead of the album art or app colour." to
        "Usa el color principal de tu fondo de pantalla en lugar de la portada del álbum o el color de la app.",
    "Gradient" to "Degradado",
    "Gradient on the small pill" to "Degradado en la píldora pequeña",
    "Always there, also when nothing is playing. Grey or white activities use Orbit's blue." to
        "Siempre visible, también cuando no suena nada. Las actividades grises o blancas usan el azul de Orbit.",
    "Colour (the wheel uses each activity's own)" to "Color (la rueda usa el de cada actividad)",
    "Strength" to "Intensidad",
    "Brightness" to "Brillo",
    "Position" to "Posición",
    "Align to the camera automatically" to "Alinear con la cámara automáticamente",
    "Finds where the front camera is on this screen (punch hole, notch or under-display camera) and centres the island on it." to
        "Detecta dónde está la cámara frontal en esta pantalla (perforación, muesca o cámara bajo la pantalla) y centra la isla en ella.",
    "Distance from top" to "Distancia desde arriba",
    "Fine-tune sideways" to "Ajuste lateral fino",
    "Double pill" to "Píldora doble",
    "Split into two pills" to "Dividir en dos píldoras",
    "When two things are active (e.g. music + a timer) a second small pill splits off. Tap it to make it the main one." to
        "Cuando hay dos cosas activas (p. ej. música + un temporizador), se separa una segunda píldora pequeña. Tócala para que sea la principal.",
    "Second pill side" to "Lado de la segunda píldora",
    "Right" to "Derecha",
    "Left" to "Izquierda",
    "Gap between pills" to "Espacio entre píldoras",

    // ---- Activities tab ----
    "What the island shows" to "Lo que muestra la isla",
    "Tap the island in the preview to see each of these as it will look." to
        "Toca la isla en la vista previa para ver cómo se verá cada una.",

    // ---- Notifications ----
    "New notifications" to "Notificaciones nuevas",
    "Show notifications on the island" to "Mostrar notificaciones en la isla",
    "A short peek for each new notification. Chats show the newest message; expand to scroll through the rest and reply." to
        "Un aviso breve por cada notificación nueva. Los chats muestran el último mensaje; expande para ver el resto y responder.",
    "Per app" to "Por app",
    "Auto, peek only, live activity or off" to "Automático, solo aviso, actividad en vivo o desactivado",
    "All auto" to "Todo automático",
    "%d changed" to "%d cambiadas",
    "Apps" to "Apps",
    "Auto picks the best fit. Peek shows a short banner. Live keeps it on the island. Off never shows it." to
        "Automático elige lo más adecuado. Aviso muestra un banner breve. En vivo la mantiene en la isla. Desactivado nunca la muestra.",
    "The phone's own pop-ups" to "Las ventanas emergentes del teléfono",
    "Open notification settings" to "Abrir ajustes de notificaciones",
    "Android shows its own pop-up for each notification too, so you may see them twice. Apps can't switch that off for you. " +
        "On Samsung, change Notification pop-up style. On Pixel and most other phones, open an app's notifications and turn off \"Pop on screen\"." to
        "Android también muestra su propia ventana emergente para cada notificación, así que puede que las veas dos veces. Las apps no pueden desactivarla por ti. " +
            "En Samsung, cambia el Estilo de ventanas emergentes de notificaciones. En Pixel y la mayoría de teléfonos, abre las notificaciones de una app y desactiva \"Mostrar en pantalla\".",
    "Waking the screen for notifications is in Behaviour → Screen off." to
        "Encender la pantalla con notificaciones está en Funciones → Pantalla apagada.",

    // ---- App list ----
    "Search apps" to "Buscar apps",
    "Auto (smart)" to "Automático (inteligente)",
    "Peek only" to "Solo aviso",
    "Live activity" to "Actividad en vivo",
    "Auto" to "Automático",
    "Peek" to "Aviso",
    "Live" to "En vivo",
    "Off" to "Desactivado",
    "On" to "Activado",
    "Cleared" to "Borrada",
    "Small pill for alerts" to "Píldora pequeña para alertas",
    "Alerts use the small pill: the icon on one side of the camera and a short label on the other, instead of the wider banner. The volume slider keeps its own size." to
        "Las alertas usan la píldora pequeña: el icono a un lado de la cámara y una etiqueta corta al otro, en lugar del banner más ancho. El control de volumen mantiene su tamaño.",
    "Hidden" to "Oculta",

    // ---- Music ----
    "Pause behaviour" to "Al pausar",
    "Close island after pause" to "Cerrar la isla tras pausar",
    "30 seconds" to "30 segundos",
    "1 minute" to "1 minuto",
    "2 minutes" to "2 minutos",
    "5 minutes" to "5 minutos",
    "10 minutes" to "10 minutos",
    "Never" to "Nunca",
    "When music is paused the island stays for this long (even if the player app drops its media session), then animates away. Playing again brings it back." to
        "Cuando pausas la música, la isla se queda este tiempo (aunque el reproductor cierre su sesión multimedia) y luego desaparece. Al volver a reproducir, regresa.",
    "Controls" to "Controles",
    "Expand the island and drag the progress bar to seek. Tap the artwork or title to open the player app." to
        "Expande la isla y arrastra la barra de progreso para avanzar o retroceder. Toca la portada o el título para abrir el reproductor.",

    // ---- Calls & alarms ----
    "Calls" to "Llamadas",
    "Calls on the island" to "Llamadas en la isla",
    "Caller, answer and decline, then the call timer with mute, speaker and hang up." to
        "Quién llama, contestar y rechazar; después, la duración de la llamada con silenciar, altavoz y colgar.",
    "Speaker button for app calls" to "Botón de altavoz en llamadas de apps",
    "For WhatsApp, Telegram and Signal calls. Android doesn't let other apps change their audio, so Speaker briefly " +
        "opens the call screen, presses the app's own speaker button and brings you back. Needs the accessibility service." to
        "Para llamadas de WhatsApp, Telegram y Signal. Android no deja que otras apps cambien su audio, así que Altavoz abre un momento " +
            "la pantalla de la llamada, pulsa el botón de altavoz de la propia app y te devuelve. Necesita el servicio de accesibilidad.",
    "When you tap Speaker on a call from an app such as WhatsApp, Telegram or Signal, Orbit uses the Accessibility " +
        "service to open that app's call screen, find its speaker button, press it, and take you back.\n\n" +
        "Orbit looks inside the call app's window only for that button, only at the moment you tap Speaker. " +
        "It reads nothing else, stores nothing, and nothing leaves your device." to
        "Cuando tocas Altavoz en una llamada de una app como WhatsApp, Telegram o Signal, Orbit usa el servicio de " +
            "Accesibilidad para abrir la pantalla de llamada de esa app, encontrar su botón de altavoz, pulsarlo y devolverte.\n\n" +
            "Orbit solo mira dentro de la ventana de la app de llamadas para buscar ese botón, y solo cuando tocas Altavoz. " +
            "No lee nada más, no guarda nada y nada sale de tu dispositivo.",
    "Agree and turn on" to "Aceptar y activar",
    "Not now" to "Ahora no",
    "Cancel" to "Cancelar",
    "Alarms" to "Alarmas",
    "Ringing alarms on the island" to "Alarmas sonando en la isla",
    "Snooze and dismiss straight from the island." to "Pospón o descarta directamente desde la isla.",

    // ---- Live activities ----
    "Ongoing notifications become live activities with working buttons. Tap the island to expand one, tap its header to open the app." to
        "Las notificaciones en curso se convierten en actividades en vivo con botones que funcionan. Toca la isla para expandir una y toca su cabecera para abrir la app.",
    "Show as live activities" to "Mostrar como actividades en vivo",
    "Timers and stopwatches" to "Temporizadores y cronómetros",
    "A live count in the pill, with pause and stop." to "Una cuenta en vivo en la píldora, con pausar y detener.",
    "Navigation" to "Navegación",
    "Next turn and distance from Maps and similar apps." to "Próximo giro y distancia de Maps y apps similares.",
    "Rides, deliveries and downloads" to "Viajes, entregas y descargas",
    "A progress ring in the pill. Uses Android 16 Live Updates when an app has them." to
        "Un anillo de progreso en la píldora. Usa las Actualizaciones en vivo de Android 16 cuando la app las tiene.",
    "Other ongoing notifications" to "Otras notificaciones en curso",
    "From apps you set to Live in Notifications → Per app." to "De las apps que pusiste en En vivo en Notificaciones → Por app.",

    // ---- Battery & charging (settings) ----
    "Charging animation" to "Animación de carga",
    "Battery fill animation with percentage, charging speed (fast / wireless) and time to full when you plug in; a short \"unplugged\" animation when you unplug." to
        "Animación de llenado con porcentaje, velocidad de carga (rápida / inalámbrica) y tiempo hasta la carga completa al conectar; una breve animación de \"desconectado\" al desconectar.",
    "Keep a battery indicator while charging" to "Mantener un indicador de batería mientras carga",
    "A small pill stays on the island; tap to expand for percentage and time to full." to
        "Una píldora pequeña se queda en la isla; tócala para ver el porcentaje y el tiempo hasta la carga completa.",
    "Alerts" to "Alertas",
    "Low battery alert" to "Alerta de batería baja",
    "Includes a button to open battery saver settings." to "Incluye un botón para abrir los ajustes de ahorro de batería.",
    "Low battery at" to "Batería baja al",
    "Critical battery alert" to "Alerta de batería crítica",
    "Critical battery at" to "Batería crítica al",
    "Full charge alert" to "Alerta de carga completa",
    "Charged target" to "Carga objetivo",

    // ---- System alerts (settings) ----
    "Each alert appears briefly on the island. Choose which ones to show and how they look. Tap Preview to see one." to
        "Cada alerta aparece un momento en la isla. Elige cuáles mostrar y cómo se ven. Toca Vista previa para ver una.",
    "Replace the system volume panel" to "Reemplazar el panel de volumen del sistema",
    "Volume keys adjust the volume silently and the island shows the slider. Needs the accessibility service; off = the island slider shows alongside the system panel." to
        "Las teclas de volumen ajustan el volumen sin el panel del sistema y la isla muestra el control. Necesita el servicio de accesibilidad; desactivado = el control de la isla aparece junto al panel del sistema.",
    "Enabled" to "Activada",
    "Icon" to "Icono",
    "Animation" to "Animación",
    "Preview" to "Vista previa",
    "Pop" to "Aparecer",
    "Slide" to "Deslizar",
    "Pulse" to "Pulso",

    // ---- Behaviour ----
    "Tap, swipe and long-press actions" to "Acciones al tocar, deslizar y mantener pulsado",
    "When it appears" to "Cuándo aparece",
    "Show the island" to "Mostrar la isla",
    "When something's happening" to "Cuando pasa algo",
    "Always (an empty pill when idle)" to "Siempre (una píldora vacía en reposo)",
    "Only during active hours" to "Solo en horas activas",
    "From" to "Desde",
    "Until" to "Hasta",
    "Hide on the lock screen" to "Ocultar en la pantalla de bloqueo",
    "Screen off" to "Pantalla apagada",
    "Wake for calls" to "Encender con llamadas",
    "Turns the screen on for an incoming call so you can answer from the island." to
        "Enciende la pantalla al recibir una llamada para que puedas contestar desde la isla.",
    "Wake for notifications" to "Encender con notificaciones",
    "Whole screen" to "Toda la pantalla",
    "Notification only" to "Solo la notificación",
    "Screen stays on for" to "La pantalla sigue encendida",
    "Phone's default" to "Lo que use el teléfono",
    "5 seconds" to "5 segundos",
    "10 seconds" to "10 segundos",
    "15 seconds" to "15 segundos",
    "Only the notification" to "Solo la notificación",
    "When the screen wakes, music, timers and other live activities stay hidden until you unlock or touch the island. Calls and alarms still show." to
        "Al encenderse la pantalla, la música, los temporizadores y otras actividades en vivo quedan ocultos hasta que desbloquees o toques la isla. Las llamadas y alarmas sí se muestran.",
    "Notification only keeps the rest of the screen black; tap it to see the lock screen. The screen turns off again after " +
        "the time above unless you unlock or touch the island (needs the accessibility service). The island can't show on the always-on display." to
        "Solo la notificación deja el resto de la pantalla en negro; tócala para ver la pantalla de bloqueo. La pantalla se vuelve a apagar tras " +
            "el tiempo de arriba, salvo que desbloquees o toques la isla (necesita el servicio de accesibilidad). La isla no puede mostrarse en Always On Display.",
    "Hide automatically" to "Ocultar automáticamente",
    "Show over full-screen apps" to "Mostrar sobre apps a pantalla completa",
    "Off: the island steps aside for videos and games. Alerts, the volume slider and calls still show. Needs the accessibility service." to
        "Desactivado: la isla se aparta en vídeos y juegos. Las alertas, el control de volumen y las llamadas siguen apareciendo. Necesita el servicio de accesibilidad.",
    "Notifications over full-screen apps" to "Notificaciones sobre apps a pantalla completa",
    "A new notification still peeks in, then the island steps aside again." to
        "Una notificación nueva aparece igualmente y luego la isla vuelve a apartarse.",
    "Hide in landscape" to "Ocultar en horizontal",
    "Hide in these apps" to "Ocultar en estas apps",
    "Video players, games and the like" to "Reproductores de vídeo, juegos y similares",
    "%d apps" to "%d apps",
    "Hide the island in these apps" to "Ocultar la isla en estas apps",
    "Tap an app to add or remove it. Needs the accessibility service to know which app is in front." to
        "Toca una app para añadirla o quitarla. Necesita el servicio de accesibilidad para saber qué app está delante.",

    // ---- Gestures (settings) ----
    "Gestures work on the island itself and never get in the way of the buttons and sliders inside it. Actions marked * need the accessibility service." to
        "Los gestos funcionan sobre la propia isla y nunca estorban a sus botones y controles. Las acciones marcadas con * necesitan el servicio de accesibilidad.",
    "On the island" to "En la isla",
    "App for %s" to "App para %s",
    "Choosing \"Launch an app\" asks which app; choose it again to change the app. A double-tap action makes single taps wait about 0.2 s, so it's off by default." to
        "Al elegir \"Abrir una app\" se te pregunta cuál; elígela de nuevo para cambiar la app. Una acción de doble toque hace que los toques simples esperen unos 0,2 s, por eso está desactivada por defecto.",
    "Expand on touch" to "Expandir al tocar",
    "Expands the moment you touch the island instead of when you let go. Only when Tap is Expand and double tap is off." to
        "Se expande en cuanto tocas la isla, no al soltar. Solo cuando Toque es Expandir y el doble toque está desactivado.",
    "On the camera" to "En la cámara",
    "With nothing on the island, an invisible target sits over the camera. While it has an action, touches there don't pass through (a swipe down from that spot, for example)." to
        "Cuando la isla está vacía, hay una zona invisible sobre la cámara. Mientras tenga una acción, los toques en ella no pasan a lo de debajo (por ejemplo, deslizar hacia abajo desde ahí).",

    // ---- Setup tab ----
    "Permissions" to "Permisos",
    "App" to "App",
    "Theme" to "Tema",
    "Match the phone" to "Como el teléfono",
    "Light" to "Claro",
    "Dark" to "Oscuro",
    "Language" to "Idioma",
    "Quick Settings tile: add \"Orbit\" from the Quick Settings editor. Tap it to turn the island on or off, long-press it to open Orbit." to
        "Botón de ajustes rápidos: añade \"Orbit\" desde el editor de ajustes rápidos. Tócalo para activar o desactivar la isla; mantenlo pulsado para abrir Orbit.",
    "About" to "Información",
    "Orbit %s. Everything stays on your device: Orbit has no internet access." to
        "Orbit %s. Todo se queda en tu dispositivo: Orbit no tiene acceso a internet.",

    // ---- Permission checklist ----
    "Notification access" to "Acceso a notificaciones",
    "Media controls, notifications, calls, timers." to "Controles multimedia, notificaciones, llamadas, temporizadores.",
    "Orbit reads your notifications and media sessions so it can show them on the island: messages, calls, " +
        "timers, navigation and the music that is playing. It also lets you press their buttons and reply from the island.\n\n" +
        "Everything stays on your device. Orbit has no internet access and never stores or sends your notifications." to
        "Orbit lee tus notificaciones y sesiones multimedia para mostrarlas en la isla: mensajes, llamadas, " +
            "temporizadores, navegación y la música que suena. También te deja pulsar sus botones y responder desde la isla.\n\n" +
            "Todo se queda en tu dispositivo. Orbit no tiene acceso a internet y nunca guarda ni envía tus notificaciones.",
    "Accessibility service" to "Servicio de accesibilidad",
    "Draws over the status bar, runs gestures, hides in apps and while the notification panel is open." to
        "Se muestra sobre la barra de estado, ejecuta gestos y se oculta en apps y con el panel de notificaciones abierto.",
    "Orbit uses Android's Accessibility API to:\n" +
        "• draw the island over the status bar and lock screen\n" +
        "• run the gestures you choose: home, recents, back, screenshot, lock screen, open the notification shade\n" +
        "• notice which app is in front, whether it is full screen, and whether the notification shade is open, so the island can hide\n" +
        "• if you turn it on, handle the volume keys for the island's volume slider\n" +
        "• if you turn on \"Speaker button for app calls\", press the speaker button on a WhatsApp, Telegram or Signal call screen when you tap Speaker\n\n" +
        "Apart from that one button, Orbit only looks at which windows are on screen (their type, size and app name), never at what is inside them. " +
        "It does not read, record or send your screen, what you type or your passwords. Nothing leaves your device." to
        "Orbit usa la API de Accesibilidad de Android para:\n" +
            "• mostrar la isla sobre la barra de estado y la pantalla de bloqueo\n" +
            "• ejecutar los gestos que elijas: inicio, recientes, atrás, captura de pantalla, bloquear pantalla, abrir el panel de notificaciones\n" +
            "• saber qué app está delante, si está a pantalla completa y si el panel de notificaciones está abierto, para que la isla pueda ocultarse\n" +
            "• si lo activas, gestionar las teclas de volumen para el control de volumen de la isla\n" +
            "• si activas \"Botón de altavoz en llamadas de apps\", pulsar el botón de altavoz en la pantalla de llamada de WhatsApp, Telegram o Signal cuando tocas Altavoz\n\n" +
            "Aparte de ese botón, Orbit solo mira qué ventanas hay en pantalla (su tipo, tamaño y nombre de app), nunca lo que hay dentro. " +
            "No lee, graba ni envía tu pantalla, lo que escribes ni tus contraseñas. Nada sale de tu dispositivo.",
    "Display over other apps" to "Mostrar sobre otras apps",
    "Only needed if the accessibility service is off." to "Solo hace falta si el servicio de accesibilidad está desactivado.",
    "Unrestricted battery" to "Batería sin restricciones",
    "Stops Android from killing Orbit in the background." to "Evita que Android cierre Orbit en segundo plano.",
    "Show which Bluetooth device connected." to "Muestra qué dispositivo Bluetooth se ha conectado.",
    "Location" to "Ubicación",
    "Android only reveals the Wi-Fi name with it. Orbit never reads your location." to
        "Android solo muestra el nombre de la Wi-Fi con este permiso. Orbit nunca lee tu ubicación.",
    "Phone" to "Teléfono",
    "Answer or hang up through Android if a call notification has no button." to
        "Contesta o cuelga a través de Android si la notificación de llamada no tiene botón.",
    "%s (optional)" to "%s (opcional)",
    "Grant" to "Permitir",
    "Agree and continue" to "Aceptar y continuar",
    "Notification access or Accessibility greyed out (\"Restricted setting\")? Open App info → ⋮ menu → Allow restricted settings, then try again." to
        "¿Acceso a notificaciones o Accesibilidad aparecen en gris (\"Ajuste restringido\")? Abre Información de la app → menú ⋮ → Permitir ajustes restringidos y vuelve a intentarlo.",
    "Open app info" to "Abrir información de la app",
    "Setup needed" to "Falta configurar",
    "Grant notification access to start" to "Permite el acceso a notificaciones para empezar",
    "Almost there" to "Casi listo",
    "Enable the accessibility service so the island can appear" to "Activa el servicio de accesibilidad para que la isla pueda aparecer",
    "All set" to "Todo listo",
    "Orbit is ready — play something" to "Orbit está listo: reproduce algo",

    // ---- Gesture names and actions ----
    "Tap" to "Toque",
    "Double tap" to "Doble toque",
    "Long press" to "Mantener pulsado",
    "Swipe left" to "Deslizar a la izquierda",
    "Swipe right" to "Deslizar a la derecha",
    "Swipe down" to "Deslizar hacia abajo",
    "Swipe up" to "Deslizar hacia arriba",
    "Tap the camera (island idle)" to "Tocar la cámara (isla en reposo)",
    "Do nothing" to "No hacer nada",
    "Expand / collapse" to "Expandir / contraer",
    "Collapse or dismiss" to "Contraer o descartar",
    "Open the activity's app" to "Abrir la app de la actividad",
    "Play / pause" to "Reproducir / pausar",
    "Next track" to "Canción siguiente",
    "Previous track" to "Canción anterior",
    "Go home" to "Ir a inicio",
    "Recent apps" to "Apps recientes",
    "Take a screenshot" to "Hacer una captura de pantalla",
    "Lock screen" to "Bloquear pantalla",
    "Open notification shade" to "Abrir el panel de notificaciones",
    "Open Quick Settings" to "Abrir ajustes rápidos",
    "Toggle flashlight" to "Encender / apagar linterna",
    "Launch an app…" to "Abrir una app…",
    "No app chosen for this gesture" to "No has elegido ninguna app para este gesto",
    "Enable the Orbit accessibility service for this gesture" to "Activa el servicio de accesibilidad de Orbit para este gesto",
    "Enable the Orbit accessibility service to open the shade" to "Activa el servicio de accesibilidad de Orbit para abrir el panel",

    // ---- Icons (alert icon picker) ----
    "Headphones" to "Auriculares",
    "Hotspot" to "Zona Wi-Fi",
    "VPN shield" to "Escudo VPN",
    "Alarm clock" to "Despertador",
    "Bell" to "Campana",
    "Do not disturb" to "No molestar",
    "Record" to "Grabar",
    "Microphone" to "Micrófono",
    "Camera" to "Cámara",
    "Airplane" to "Avión",
    "Data arrows" to "Flechas de datos",
    "Flashlight" to "Linterna",
    "Lightning" to "Rayo",
    "Battery" to "Batería",
    "Check mark" to "Marca de verificación",
    "Palette" to "Paleta",
    "Music note" to "Nota musical",
    "Touch" to "Toque táctil",
    "Sliders" to "Controles deslizantes",
    "Eye" to "Ojo",
    "Waveform" to "Onda",
    "Gear" to "Engranaje",
    "Send" to "Enviar",
    "Exclamation" to "Exclamación",
    "Play" to "Reproducir",
    "Pause" to "Pausa",
    "Previous" to "Anterior",
    "Next" to "Siguiente",

    // ---- Alert types ----
    "Wi-Fi connected / disconnected" to "Wi-Fi conectado / desconectado",
    "Bluetooth device connected / disconnected" to "Dispositivo Bluetooth conectado / desconectado",
    "Hotspot on / off" to "Zona Wi-Fi activada / desactivada",
    "VPN connected / disconnected" to "VPN conectada / desconectada",
    "Next alarm set / changed" to "Próxima alarma programada / cambiada",
    "Volume slider" to "Control de volumen",
    "Ringer mode (ring / vibrate / silent)" to "Modo de sonido (sonido / vibración / silencio)",
    "Do Not Disturb on / off" to "No molestar activado / desactivado",
    "Screen recording (red dot + timer)" to "Grabación de pantalla (punto rojo + tiempo)",
    "Microphone in use (orange dot)" to "Micrófono en uso (punto naranja)",
    "Camera in use (green dot)" to "Cámara en uso (punto verde)",
    "Airplane mode" to "Modo avión",
    "NFC on / off" to "NFC activado / desactivado",
    "Mobile data connected / lost" to "Datos móviles conectados / perdidos",
    "Flashlight on / off" to "Linterna activada / desactivada",

    // ---- System alerts on the island ----
    "Mobile data connected" to "Datos móviles conectados",
    "Mobile data lost" to "Sin datos móviles",
    "VPN connected" to "VPN conectada",
    "VPN disconnected" to "VPN desconectada",
    "Wi-Fi connected" to "Wi-Fi conectado",
    "Wi-Fi disconnected" to "Wi-Fi desconectado",
    "Hotspot on" to "Zona Wi-Fi activada",
    "Hotspot off" to "Zona Wi-Fi desactivada",
    "Alarm cleared" to "Alarma eliminada",
    "Alarm set" to "Alarma programada",
    "Ring" to "Sonido",
    "Vibrate" to "Vibración",
    "Silent" to "Silencio",
    "Sound on" to "Sonido activado",
    "Sound off" to "Sonido desactivado",
    "Sound and vibration off" to "Sin sonido ni vibración",
    "Do Not Disturb off" to "No molestar desactivado",
    "Do Not Disturb on" to "No molestar activado",
    "Airplane mode on" to "Modo avión activado",
    "Airplane mode off" to "Modo avión desactivado",
    "NFC on" to "NFC activado",
    "NFC off" to "NFC desactivado",
    "Bluetooth device" to "Dispositivo Bluetooth",
    "%d%% battery" to "%d%% de batería",
    "Connected" to "Conectado",
    "Disconnected" to "Desconectado",
    "Media" to "Multimedia",
    "Call" to "Llamada",
    "Notification" to "Notificación",
    "System" to "Sistema",
    "Bluetooth call" to "Llamada Bluetooth",
    "Flashlight on" to "Linterna activada",
    "Flashlight off" to "Linterna desactivada",
    "Camera in use" to "Cámara en uso",
    "Microphone in use" to "Micrófono en uso",
    "Recording screen" to "Grabando pantalla",
    "Muted" to "Silenciado",

    // ---- Battery on the island ----
    "Charging" to "Cargando",
    "Wireless charging" to "Carga inalámbrica",
    "Fast charging" to "Carga rápida",
    "%d h %d min to full" to "Carga completa en %d h %d min",
    "%d min to full" to "Carga completa en %d min",
    "Unplugged" to "Desconectado del cargador",
    "%d%% remaining" to "%d%% restante",
    "Battery critical" to "Batería crítica",
    "Battery low" to "Batería baja",
    "Fully charged" to "Carga completa",
    "Charged to %d%%" to "Cargada al %d%%",
    "You can unplug" to "Ya puedes desconectarlo",
    "Battery saver" to "Ahorro de batería",

    // ---- Calls, alarms, timers, chats on the island ----
    "Reply" to "Responder",
    "You: %s" to "Tú: %s",
    "Incoming call" to "Llamada entrante",
    "Answer" to "Contestar",
    "Decline" to "Rechazar",
    "On call" to "En llamada",
    "Hang up" to "Colgar",
    "Mute" to "Silenciar",
    "Unmute" to "Activar micro",
    "Speaker" to "Altavoz",
    "Earpiece" to "Auricular",
    "Back" to "Atrás",
    "Alarm" to "Alarma",
    "Timer" to "Temporizador",
    "Stopwatch" to "Cronómetro",
    "Paused" to "En pausa",
)
