# MauriVoice

Aplicación Android nativa en Kotlin para lectura de notificaciones y asistencia por voz en español.

## Funciones de esta primera versión
- Lectura local de notificaciones de aplicaciones seleccionadas mediante NotificationListenerService.
- Voz española mediante Android TextToSpeech.
- Dictado de texto con el reconocedor de voz disponible en el dispositivo.
- Vista previa hablada del texto dictado.
- Flujo inicial para indicar un destinatario y abrir WhatsApp.
- Selección del modo de nota de voz automático experimental o semiautomático.
- Servicio de accesibilidad como punto de extensión.

## Compilación automática
El workflow Android APK compila la variante debug en cada push a main y cuando se ejecuta manualmente desde Actions. El archivo app-debug.apk se publica como artefacto descargable durante 30 días.

Requisitos: JDK 17, Android SDK 35 y Gradle 8.9.

## Instalar y configurar
1. Descarga el artefacto MauriVoice-debug-apk desde una ejecución correcta del workflow.
2. Instala app-debug.apk en Android.
3. Abre MauriVoice.
4. Activa el acceso a notificaciones y habilita las aplicaciones que quieres que lea.
5. Concede permiso de micrófono/contactos cuando corresponda.
6. Activa accesibilidad solo si deseas probar futuras funciones asistidas de WhatsApp.

## Estado y limitaciones conocidas
Esta es una primera base de desarrollo, no la versión final:
- La respuesta de texto directamente desde cada notificación mediante RemoteInput aún no está integrada.
- El flujo de nota de voz identifica el nombre dictado y abre WhatsApp, pero el usuario debe confirmar el chat y operar el control de grabación.
- Los modos automático y semiautomático están guardados como preferencia visual; la automatización de grabación aún no se ejecuta.
- WhatsApp no ofrece una API pública general para enviar notas de voz desde una app externa. Cualquier automatización de interfaz debe ser optativa, accesible, probada por versión y requerir confirmación antes del envío.
- La lectura solo puede pronunciar el contenido que la aplicación emisora expone en la notificación.
- Deben probarse los permisos y el comportamiento en un dispositivo real, incluido Motorola Edge 50 Neo.

## Privacidad
Los mensajes se procesan localmente en esta versión. No se suben conversaciones ni grabaciones a servidores. No hay escucha permanente del micrófono ni envío automático de mensajes o audios.
