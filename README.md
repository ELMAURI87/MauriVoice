# MauriVoice

Proyecto Android nativo para asistencia por voz y lectura de notificaciones.

## Estado
Repositorio inicializado. La implementación y las pruebas de compilación quedan pendientes.

## Objetivos
- Lectura configurable de notificaciones mediante TextToSpeech.
- Dictado de respuestas de texto con confirmación.
- Flujo asistido para notas de voz de WhatsApp, sujeto a las limitaciones de accesibilidad de Android y WhatsApp.
- Compilación automatizada mediante GitHub Actions.

## Seguridad y privacidad
El acceso a notificaciones, contactos, micrófono y servicios de accesibilidad requiere permisos explícitos del usuario. La aplicación debe indicar cuándo utiliza el micrófono y pedir confirmación antes de enviar mensajes.
