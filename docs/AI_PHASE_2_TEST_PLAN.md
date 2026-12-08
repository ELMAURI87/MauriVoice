# MauriVoice AI — plan de pruebas de la fase 2

Dispositivo de referencia: Motorola Edge 50 Neo, Android 16.

## A. Activación y permisos

- [ ] Primera apertura explica por qué se necesita el micrófono.
- [ ] El usuario activa voluntariamente «Escucha permanente».
- [ ] Android muestra la notificación persistente del servicio.
- [ ] La app indica claramente cuándo está escuchando.
- [ ] Denegar el permiso no provoca cierres.
- [ ] Revocar el permiso detiene la escucha y actualiza el estado.
- [ ] El botón «Detener escucha» apaga el servicio y libera el micrófono.

## B. Palabra de activación local

- [ ] «Mauri» detectado en primer plano.
- [ ] «Mauri» detectado con pantalla bloqueada.
- [ ] «Mauri» detectado con pantalla apagada.
- [ ] Prueba con ruido de calle y conversación de fondo.
- [ ] Prueba con TV/radio para medir falsos positivos.
- [ ] No se activa repetidamente mientras MauriVoice está leyendo.
- [ ] Después de cada comando vuelve al modo de espera.
- [ ] Si falla el modelo, la app informa y mantiene disponibles los controles manuales.

## C. Comandos locales

- [ ] «Mauri, para» detiene voz y vacía cola.
- [ ] «Mauri, pausa» pausa.
- [ ] «Mauri, continúa» reanuda.
- [ ] «Mauri, repite» repite el último mensaje.
- [ ] «Mauri, silencio» bloquea nuevas lecturas.
- [ ] Los comandos funcionan sin Internet.
- [ ] Los comandos no requieren llamada a Gemini.

## D. Auriculares y audio

- [ ] Botón Play/Pause Bluetooth.
- [ ] Botón Stop, si el auricular lo expone.
- [ ] Controles de auriculares con cable, si están disponibles.
- [ ] Controles multimedia de la pantalla de bloqueo.
- [ ] Desconectar auriculares cambia correctamente la salida de audio.
- [ ] Las llamadas tienen prioridad y no dejan el micrófono capturado.
- [ ] Se puede detener la lectura aunque el teléfono esté bloqueado.

## E. Gemini

- [ ] La clave se introduce manualmente.
- [ ] La clave no aparece en logs ni archivos del repositorio.
- [ ] Probar conexión no envía contenido de notificaciones.
- [ ] Resumen solo tras solicitud del usuario.
- [ ] Traducción solo tras solicitud del usuario.
- [ ] Respuesta generada queda como borrador.
- [ ] No se envía nada sin confirmación explícita.
- [ ] Error de red permite volver al modo local.
- [ ] Error 401/403 informa de clave inválida/permisos.
- [ ] Error 429 informa de límite/cuota y no entra en bucle de reintentos.

## F. Batería y estabilidad

- [ ] Medición de consumo en reposo durante 1 hora.
- [ ] Medición de consumo con pantalla apagada durante 8 horas.
- [ ] Reinicio del dispositivo y comportamiento de inicio documentado.
- [ ] El servicio no se reinicia en bucle si Android lo detiene.
- [ ] No hay bloqueo del micrófono tras cerrar la app.
- [ ] Prueba de al menos 100 activaciones y comandos.

## Regla de publicación

No marcar «escucha permanente» como terminada hasta completar las pruebas B, A y F en el dispositivo real. Una compilación correcta de GitHub Actions no demuestra por sí sola que la función funciona en el teléfono.
