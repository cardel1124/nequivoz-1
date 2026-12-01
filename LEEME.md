# Nequi Voz

App Android que dice en voz alta cuánto y quién te envió plata por Nequi.
Lee las notificaciones de la app de Nequi (no usa internet, no pide claves).

## Obtener el APK (elige una)
**A. Android Studio:** File > Open > esta carpeta > Build > Build APK(s).
**B. Sin instalar nada (GitHub):** crea un repositorio, sube esta carpeta, entra a
la pestaña *Actions* > *Compilar APK* > descarga `NequiVoz-APK` (contiene app-debug.apk).

## Instalar y configurar (una sola vez)
1. Instala el APK (permite "instalar apps desconocidas").
2. Abre Nequi Voz > botón 1 > activa "Nequi Voz" en acceso a notificaciones.
   Si Android lo bloquea ("configuración restringida"): botón "abrir info de la app" >
   menú ⋮ > "Permitir configuración restringida", y vuelve a activarlo.
3. Botón 2: quita la optimización de batería (para que no lo cierre).
4. Botón 3: prueba la voz.
5. Deja activadas las notificaciones de la app Nequi.

## Si una notificación no la lee bien
Abre Nequi Voz: abajo está el historial con el texto exacto recibido.
Cópialo y mándaselo a Claude para ajustar el extractor (NequiParser.kt).
