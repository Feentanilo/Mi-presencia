# MiPresencia (Android)

## Compilar (una sola vez, en la compu)
1. Instala Android Studio.
2. Entra a https://discord.com/developers/applications, crea una aplicación y copia su **Application ID**.
3. En esa misma aplicación activa **Social SDK** y descarga el SDK para C++.
4. Del ZIP, copia `discord_partner_sdk.aar` (carpeta `lib/release`) a `app/libs/`.
5. Abre la carpeta MiPresencia en Android Studio y deja que instale lo que pida (SDK 35, NDK, CMake).
6. Conecta el teléfono con depuración USB y dale a Run.

## En el teléfono
1. Ten Discord instalado y con sesión iniciada.
2. Abre MiPresencia, pega el Application ID y toca "Guardar y conectar".
3. Toca "Dar permiso de notificaciones" y activa MiPresencia.
   En Android 13+, si sale bloqueado: Ajustes > Apps > MiPresencia > menú ⋮ > Permitir ajustes restringidos.
4. Reproduce algo.

## Si algo falla
- Copia el texto de "Diagnostico" y el error de Discord, o el error de Android Studio.
- Después de reiniciar el teléfono, abre MiPresencia una vez.
- Si Android la cierra, quítale la optimización de batería.
