# Locator Bar Mod (Fabric 26.4)

Barra localizadora tipo radar: muestra a los demás jugadores con su nombre, la cara de su skin y la distancia, hasta **50.000 bloques**.

## Cómo funciona
- **Servidor**: cada 0,5 s envía a cada jugador las coordenadas (X, Z) de los demás jugadores de su dimensión. Esto es lo que permite verlos a 50.000 bloques (un cliente solo conoce las entidades cercanas).
- **Cliente**: dibuja la barra arriba, calcula el ángulo hacia cada jugador respecto a donde miras, y pinta su cara (capa base + sombrero).
- **SkinRestorer**: la cara se toma de la lista de jugadores del servidor, que ya lleva la skin restaurada, así que funciona sin configuración extra.
- **El mod debe estar en el servidor y en los clientes.** En un solo jugador funciona directamente.

## Controles (Opciones > Controles > "Locator Bar", o dentro de los ajustes del mod)
- `K`: activar/desactivar la barra
- `O`: abrir ajustes

Ajustes: Mod Menu > Locator Bar > botón de configuración, o la tecla `O`.

## Archivos de configuración
- `config/locatorbar-client.json`: distancia, ancho, opacidad, nombres, caras...
- `config/locatorbar-server.json`: `maxRange` (máx. 50000), `updateIntervalTicks`, `hideSpectators`

## Compilar
Requisitos: JDK 25.
1. En `gradle.properties` pon en `modmenu_version` la versión de Mod Menu para 26.4 (https://modrinth.com/mod/modmenu).
2. Abre la carpeta en IntelliJ IDEA (importa el proyecto Gradle) o ejecuta `gradle build` con Gradle 9.8+. (No incluye `gradlew`: copia el wrapper de la plantilla oficial de Fabric si lo prefieres.)
3. El `.jar` queda en `build/libs/` (usa el que NO termina en `-sources`).

Si Loom/Fabric API tienen otro número de versión, ajústalo en `gradle.properties`.
