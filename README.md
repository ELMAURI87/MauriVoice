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


## MauriVoice AI — herramientas Gemini (fase implementada)

- Pantalla **MauriVoice AI** accesible desde la pantalla principal.
- Introducción de API Key personal.
- Cifrado AES/GCM con clave protegida por Android Keystore.
- La clave no se incluye en el repositorio ni en BuildConfig.
- Funciones bajo demanda: resumir, traducir al español, explicar y preparar borradores de respuesta.
- Solo se envía el texto que el usuario pega en el campo y cuando pulsa una acción.
- Manejo de errores de clave, permisos, modelo y cuota (HTTP 429).
- Modelo inicial configurable desde la pantalla de Gemini; valor predeterminado `gemini-2.5-flash`.

**Privacidad:** no se envían automáticamente notificaciones ni conversaciones a Gemini. El usuario debe copiar/pegar el texto y solicitar una operación. La respuesta es un borrador; no se envía a WhatsApp.

**Seguridad:** el cifrado en Android Keystore protege la clave almacenada en reposo, pero una clave usada por una app cliente no es imposible de extraer de un dispositivo controlado por su propietario. No reutilices esta APK con una clave que quieras mantener secreta frente a otros usuarios.

## Distribución personal sin caducidad de descarga

El workflow genera una APK y la publica como activo de una GitHub Release con etiqueta `personal-build-N`. Los activos de Release no caducan automáticamente a los 7/30/90 días; permanecen hasta su eliminación manual. El artefacto temporal de Actions se conserva 90 días como copia secundaria.

**Firma:** esta compilación usa la firma debug de Android generada en el runner. La APK instalada no caduca, pero las compilaciones de distintos runners pueden tener firmas diferentes. Para instalar una futura versión encima sin desinstalar la anterior, configura una clave de firma personal persistente en GitHub Actions Secrets. No publiques ni subas un keystore al repositorio.
