# Configuración de Gemini para MauriVoice

## Modalidad elegida

MauriVoice utilizará la clave API personal del propietario, introducida desde la pantalla de ajustes de la aplicación. La clave no debe compartirse ni subirse al repositorio.

## Obtener o revisar la clave

1. Abre Google AI Studio: https://aistudio.google.com/app/apikey
2. Inicia sesión con la cuenta propietaria de la clave.
3. Crea o selecciona una clave para el proyecto correcto.
4. Revisa las cuotas y condiciones que aparecen en AI Studio y Google AI for Developers.
5. No pegues la clave en conversaciones públicas, issues, commits, README ni archivos de configuración versionados.

## Cómo se utilizará en MauriVoice

La futura pantalla Ajustes > Gemini permitirá:
- Introducir la clave manualmente.
- Guardarla cifrada con Android Keystore.
- Probar la conexión sin enviar notificaciones personales.
- Borrar la clave del dispositivo.
- Consultar el estado de conexión y los errores de cuota sin mostrar el secreto.

La clave será personal y local a la instalación. No se incluirá en el APK generado por GitHub Actions.

## Advertencia de seguridad importante

El almacenamiento cifrado protege la clave en reposo, pero una aplicación Android que llama directamente a una API con una clave de usuario no puede garantizar que esa clave sea imposible de extraer por alguien que controle el dispositivo o inspeccione el proceso. Para una versión distribuida públicamente, la opción preferible es una integración gestionada como Firebase AI Logic con App Check, o un backend propio que mantenga el secreto fuera del APK.

## Privacidad

MauriVoice no enviará de forma automática todas las notificaciones a Gemini. Las funciones de IA deberán activarse bajo demanda, enviando solo el texto mínimo necesario. Los comandos esenciales («Mauri, para», «pausa», «continúa») serán locales y funcionarán sin conexión.

## Nivel gratuito y límites

El nivel gratuito, modelos disponibles, límites de solicitudes y condiciones de uso pueden cambiar. La aplicación debe tratar errores de cuota (por ejemplo, HTTP 429) de forma clara y ofrecer continuar en modo local. No se debe anunciar Gemini como ilimitado ni garantizar que todas las funciones sean gratuitas para siempre.
