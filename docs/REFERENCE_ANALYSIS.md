# Análisis de repositorios de referencia para MauriVoice

Fecha de revisión: 2026-12-09.

Este documento distingue entre ideas de producto, componentes reutilizables y código que no debe copiarse sin permiso o sin aceptar sus obligaciones de licencia.

| Proyecto | Qué aporta | Licencia/decisión |
|---|---|---|
| Voice Notify — https://github.com/pilot51/voicenotify | Lectura de notificaciones, filtros, periodos de silencio y acciones para silenciar. Su arquitectura histórica se apoya en Accessibility. | Apache-2.0. Puede estudiarse y reutilizarse código respetando avisos, licencia y atribuciones. No se copia código en esta fase. |
| SpeakThat — https://github.com/mitchib1440/SpeakThat | Referencia más completa para colas de lectura, filtros, reglas, pausa y controles rápidos. | GPL-3.0. No se copia código. Una integración de código derivado implicaría obligaciones GPL para la obra combinada; mantener la implementación propia evita asumirlas inadvertidamente. |
| Aaria — https://github.com/singhh-aakashh/aaria | Arquitectura de asistente manos libres: NotificationListenerService, RemoteInput, stop/wake words y reconocimiento local. | No se encontró una licencia declarada ni un archivo LICENSE en la raíz revisada. No reutilizar código sin autorización expresa. |
| Sanna — https://github.com/sannabotdev/sannabotapp | Referencia de automatización por voz, acciones mediante accesibilidad y flujos multi-paso. | La API del repositorio no declara licencia y no se encontró LICENSE en la raíz revisada. No reutilizar código sin autorización expresa. Además, sus funciones de agente pueden requerir credenciales de servicios externos, por lo que no se asumen como gratuitas. |

## Decisiones para MauriVoice

1. Mantener Kotlin nativo y NotificationListenerService para captura de notificaciones.
2. Mantener TextToSpeech del sistema para lectura sin coste por llamada.
3. Controlar explícitamente la cola de lectura desde MauriVoice. La documentación oficial de Android confirma que TextToSpeech.stop() interrumpe el enunciado actual y descarta el resto de la cola; UtteranceProgressListener permite seguir el estado de cada enunciado.
4. Añadir reconocimiento offline con un motor open source y un modelo español empaquetado o descargable con consentimiento. Vosk dispone de una demostración Android de reconocimiento offline; se comparará tamaño, precisión y consumo antes de elegirlo. No descargar modelos grandes silenciosamente.
5. Evaluar activación por palabra clave local como fase independiente: requiere escucha sostenida, servicio en primer plano, indicador visible, control de batería y una forma clara de desactivarla.
6. No prometer envío automático de notas de voz de WhatsApp. Mantener el flujo manual hasta disponer de una vía compatible, segura y verificable.
7. Validar todas las funciones en un teléfono real antes de declarar MauriVoice terminado.

## Cambios de control de voz ya enviados a main

- SpeechControl.kt: acciones internas STOP, PAUSE, RESUME, MUTE y UNMUTE.
- NotificationReaderService.kt: cola propia, interrupción inmediata, pausa con reanudación del texto actual, y bloqueo de nuevas lecturas cuando está silenciado.
- MainActivity.kt: botones visibles para detener, pausar y continuar, más interruptor para silenciar.

Estos cambios necesitan confirmación de compilación y prueba física. La pausa vuelve a pronunciar el texto actual desde el principio; no puede continuar exactamente desde la sílaba donde se interrumpió.
