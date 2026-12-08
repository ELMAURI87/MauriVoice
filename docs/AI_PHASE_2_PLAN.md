# MauriVoice AI — Fase 2: arquitectura y plan técnico

## Decisiones confirmadas

- Activación: escucha permanente de la palabra **«Mauri»**, también con pantalla apagada y móvil bloqueado.
- Inteligencia: modo híbrido. Los controles esenciales y la detección de activación funcionan localmente; Gemini se usa para comprensión, resúmenes y redacción cuando hay conexión.
- Gemini: el usuario utilizará su propia clave API. La clave nunca se incluirá en el repositorio ni se incrustará como constante en el APK.
- Plataforma: Android nativo, Kotlin.
- Objetivo de coste: utilizar el nivel gratuito disponible, respetando sus cuotas y límites vigentes. No prometer uso ilimitado.

## Estado real

Esta rama documenta y prepara la siguiente fase. **La escucha permanente, la integración Gemini y los controles por auriculares todavía no están implementados en el código de la APK.** La versión actual conserva la lectura de notificaciones, TTS, controles internos y dictado manual ya existentes.

## Arquitectura propuesta

### 1. Servicio local de palabra de activación

Crear un servicio Android en primer plano, por ejemplo `WakeWordService`, con:

- Detección local de «Mauri» mediante Keyword Spotting de sherpa-onnx.
- Modelo de detección descargable desde una fuente oficial y con licencia comprobada; no introducir modelos de terceros sin verificar su licencia y procedencia.
- Audio PCM capturado mediante `AudioRecord`, con configuración compatible con el modelo seleccionado.
- Notificación persistente y canal propio que indique claramente que el micrófono está activo.
- Acción visible para pausar/reanudar la escucha y detener el servicio.
- Gestión de permisos, denegación, revocación y errores de micrófono.
- Liberación del micrófono cuando otra aplicación prioritaria lo necesite, cuando haya una llamada o cuando el usuario desactive la escucha.
- Estado de batería y diagnóstico. No usar un WakeLock permanente por defecto.

La documentación de sherpa-onnx declara soporte Android y Keyword Spotting local. La selección final del modelo para «Mauri» requiere comprobar idioma, posibilidad de personalizar la frase, tamaño, licencia y rendimiento en el Motorola Edge 50 Neo.

### 2. Reconocimiento de comandos local

Tras detectar «Mauri», mantener una ventana breve de escucha para comandos locales:

- «para» / «detente»: detener TTS inmediatamente y vaciar la cola.
- «pausa»: pausar la lectura actual.
- «continúa»: reanudar.
- «repite»: volver a leer el último mensaje.
- «silencio»: silenciar nuevas lecturas.
- «activa la voz»: quitar el silencio.

Estos comandos no deben llamar a Gemini. El reconocimiento local posterior a la palabra de activación debe utilizar un modelo ASR offline compatible. Si no se detecta un comando válido, cerrar la ventana y volver al estado de espera.

### 3. Controles de auriculares

Integrar controles de transporte multimedia de Android y una sesión multimedia:

- Play/Pause: pausar o continuar lectura.
- Stop: detener y vaciar cola.
- Compatibilidad a probar con Bluetooth A2DP, auriculares con cable y controles del sistema.
- No asumir que todos los fabricantes envían el mismo evento. Probar cada tipo de control.
- Mantener también acciones en la notificación persistente de MauriVoice.

### 4. Integración Gemini en modo híbrido

Crear una capa independiente `GeminiAssistant` que solo se invoque para tareas de IA:

- Resumir un grupo de notificaciones que el usuario seleccione.
- Explicar o traducir un mensaje.
- Preparar una respuesta con tono formal, cercano o breve.
- Interpretar una petición hablada y devolver una intención estructurada.
- Nunca enviar mensajes, borrar datos ni ejecutar acciones sensibles sin confirmación explícita.

Reglas de privacidad:
- No enviar automáticamente todas las notificaciones a Gemini.
- Enviar solo el texto mínimo necesario después de una acción del usuario o una preferencia explícita.
- Excluir por defecto códigos de un solo uso, notificaciones bancarias y contenido marcado como privado.
- Mostrar cuándo se va a enviar texto a Gemini y permitir cancelar.
- No enviar audio continuo a Gemini para detectar la palabra «Mauri».
- No registrar claves ni contenido privado en Logcat.

### 5. Gestión de la API Key personal

- El usuario introduce su clave en Ajustes > Gemini.
- Guardar el secreto cifrado con una clave protegida por Android Keystore.
- No incluir la clave en Git, archivos de configuración, BuildConfig, recursos, capturas, logs ni telemetría.
- Añadir botón para probar conexión, borrar clave y mostrar estado sin revelar el secreto.
- Limitar las solicitudes, establecer timeout, tratar errores 401/403/429 y permitir modo local si no hay cuota o conexión.
- El cifrado en el dispositivo protege los datos almacenados, pero no convierte una clave cliente en un secreto imposible de extraer de un APK controlado por el usuario. Para distribuir la aplicación a terceros, valorar Firebase AI Logic con App Check u otra arquitectura respaldada por servidor.

### 6. Seguridad de acciones

- «Mauri, para» siempre se ejecuta localmente, sin red ni Gemini.
- Las respuestas generadas se muestran/leen como borrador.
- Envío mediante RemoteInput solo si la notificación ofrece una acción válida; pedir confirmación antes de enviar.
- La grabación y envío de notas de voz nativas de WhatsApp no se debe prometer como automatización universal. El usuario mantiene el control de grabar y enviar.
- Gemini no puede decidir por sí mismo abrir chats, enviar mensajes o compartir datos.

## Fases de implementación

### Fase 2A — base segura
1. Crear preferencias de privacidad y estado del asistente.
2. Añadir pantalla de configuración de Gemini y almacenamiento cifrado de la clave.
3. Crear cliente de red aislado y pruebas de conectividad, sin enviar notificaciones automáticamente.
4. Añadir límites, cancelación, timeout y manejo de cuota.

### Fase 2B — palabra de activación
1. Seleccionar y validar modelo sherpa-onnx para «Mauri».
2. Añadir servicio foreground y canal de notificación.
3. Integrar AudioRecord y KWS local.
4. Añadir máquina de estados: INACTIVO → ESCUCHANDO_MAURI → ESCUCHANDO_COMANDO → EJECUTANDO → ESCUCHANDO_MAURI.
5. Validar pantalla apagada, bloqueo, ahorro de batería y reinicio.

### Fase 2C — comandos y auriculares
1. Integrar ASR local para comandos en español.
2. Enlazar comandos STOP/PAUSE/RESUME/MUTE con SpeechControl.
3. Añadir MediaSession y acciones multimedia.
4. Probar Bluetooth, cable y botones del sistema.

### Fase 2D — funciones Gemini
1. Añadir resumen bajo demanda.
2. Añadir traducción y explicación.
3. Añadir redacción de respuestas.
4. Añadir vista previa, lectura y confirmación de envío.

## Criterios de aceptación

- «Mauri, para» detiene el TTS en menos de un segundo en pruebas repetidas, sin Internet.
- La detección funciona con pantalla bloqueada y pantalla apagada en el dispositivo objetivo, con notificación visible y permiso concedido.
- La escucha se detiene al revocar el permiso o al pulsar detener.
- La aplicación no mantiene el micrófono abierto después de desactivar la escucha.
- Los controles multimedia funcionan o se documentan sus limitaciones por modelo de auricular.
- La clave Gemini no aparece en el repositorio ni en logs.
- Ningún contenido de notificación se transmite a Gemini sin acción o permiso explícito.
- Si Gemini no está disponible, lectura y comandos locales siguen funcionando.

## Referencias técnicas

- sherpa-onnx (Apache-2.0): https://github.com/k2-fsa/sherpa-onnx
- Keyword Spotting: https://k2-fsa.github.io/sherpa/onnx/kws/
- Firebase AI Logic y App Check para Android: https://firebase.google.com/docs/ai-assistance/ai-studio-integration

## Pendiente antes de compilar la implementación

- Seleccionar un modelo KWS adecuado para la palabra «Mauri» y comprobar su licencia.
- Definir si la escucha debe detenerse automáticamente durante llamadas y grabaciones de otras apps (recomendado: sí).
- Medir consumo real de batería en el Motorola Edge 50 Neo.
- Verificar las restricciones de ejecución en segundo plano de Android 16 y el tipo de servicio foreground aplicable antes de declarar permisos.
