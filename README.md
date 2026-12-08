# MauriVoice

Aplicación Android nativa en Kotlin para leer notificaciones y permitir dictar respuestas en español, priorizando componentes gratuitos del propio Android.

## Coste
- Sin suscripciones, anuncios, servidor propio ni API de IA de pago.
- Lectura mediante Android Text-to-Speech (motor instalado en el teléfono).
- Dictado mediante el servicio de reconocimiento de voz disponible en Android. La disponibilidad de reconocimiento sin conexión depende del motor/idioma instalado en el dispositivo.
- Respuestas de texto mediante Android RemoteInput, cuando la aplicación emisora ofrece una acción de respuesta compatible.
- No se envían mensajes ni audios automáticamente sin una acción explícita del usuario.

## Funciones implementadas en esta versión
- NotificationListenerService para recibir eventos de notificación.
- Extracción de título y texto ampliado, texto normal, líneas y mensajes de notificaciones MessagingStyle.
- Lectura en español mediante TextToSpeech.
- Cola de lectura gestionada por MauriVoice.
- Controles de detener inmediatamente, pausar, continuar y silenciar nuevas lecturas.
- Preferencia para leer todas las aplicaciones o filtrar aplicaciones conocidas.
- Indicador de acceso y conexión del servicio de notificaciones.
- Dictado de voz en español mediante el reconocedor instalado en Android.
- Vista previa hablada del texto reconocido.
- Envío de texto por RemoteInput usando la última acción de respuesta capturada, cuando exista.
- Flujo separado para preparar una nota de voz: dictar destinatario y abrir WhatsApp para completar manualmente la grabación.

## Instalación y configuración
1. Instala la APK debug generada por GitHub Actions.
2. Abre MauriVoice y pulsa **Activar acceso a notificaciones**.
3. En los ajustes de Android, habilita MauriVoice en Acceso a notificaciones.
4. Vuelve a MauriVoice y comprueba que el estado indique que el acceso está concedido y el servicio conectado.
5. Usa **DETENER LECTURA AHORA** para cortar la voz y vaciar la cola; **PAUSAR** para guardar el texto actual y detenerlo; **CONTINUAR** para volver a leerlo; o **Silenciar nuevas notificaciones** para bloquear la lectura automática.
6. Deja activada la opción **Leer notificaciones de todas las aplicaciones**, o desactívala y selecciona las aplicaciones deseadas.
7. Comprueba que Android tenga instalado y configurado un motor TTS con voz española.
8. Concede el permiso de micrófono cuando quieras dictar.
9. Pulsa **Dictar una respuesta**, habla y revisa el texto antes de confirmar el envío.

## Notas importantes sobre Android y WhatsApp
- MauriVoice solo puede leer el contenido que la aplicación emisora incluye en su notificación. No puede recuperar mensajes completos que WhatsApp u otra aplicación no exponga.
- El dictado se inicia al pulsar el botón; esta compilación no mantiene el micrófono abierto ni incorpora una palabra de activación permanente.
- El reconocimiento de voz puede depender de la aplicación de reconocimiento configurada en el dispositivo. Para dictado totalmente offline hay que instalar/usar un motor y modelo local compatible.
- RemoteInput solo funciona cuando la notificación contiene una acción de respuesta válida y vigente. Algunas notificaciones no ofrecen esa acción.
- WhatsApp no ofrece una API pública general para que aplicaciones externas graben y envíen notas de voz nativas. En esta versión el usuario debe confirmar el chat, iniciar/detener la grabación y enviar desde WhatsApp.
- La duración de la lectura en segundo plano y el inicio automático pueden depender de las restricciones de batería del fabricante. Si el servicio se desconecta, revisa Acceso a notificaciones y la configuración de batería de Android.

## Compilación
GitHub Actions ejecuta gradle assembleDebug en cada push a main y publica app/build/outputs/apk/debug/app-debug.apk como artefacto durante 30 días.

Requisitos: JDK 17, Android Gradle Plugin 8.7.3, Kotlin 2.0.21 y Gradle 8.9.

## Estado de calidad
Esta es una versión de desarrollo. Debe validarse en dispositivos reales con notificaciones reales de WhatsApp, Telegram y otras aplicaciones. No se debe considerar funcional una característica hasta probarla en el teléfono de destino.

## Siguiente fase: MauriVoice AI

Se ha preparado la rama `feature/maurivoice-ai-phase-2` con la arquitectura y los criterios de aceptación para la siguiente etapa:

- Escucha permanente de «Mauri» mediante detección local offline, con servicio Android en primer plano y notificación visible.
- Comandos esenciales locales: parar, pausa, continuar, repetir y silencio.
- Controles multimedia para auriculares y pantalla de bloqueo.
- Gemini en modo híbrido para resúmenes, traducción y borradores de respuesta, solo bajo demanda.
- Clave API personal introducida por el usuario; nunca debe incluirse en el repositorio ni en el APK.
- Pruebas específicas para Motorola Edge 50 Neo / Android 16, batería, falsos positivos y privacidad.

Documentación:
- [Arquitectura y fases de implementación](docs/AI_PHASE_2_PLAN.md)
- [Configuración y seguridad de Gemini API](docs/GEMINI_API_KEY_SETUP.md)
- [Plan de pruebas del dispositivo](docs/AI_PHASE_2_TEST_PLAN.md)

**Importante:** esta rama prepara el diseño técnico, no activa todavía la escucha permanente ni conecta Gemini en la APK. Esas funciones requieren implementación, compilación y pruebas reales antes de anunciarlas como disponibles.

