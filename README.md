# Herbarium

Launcher minimalista para Android construido con **Kotlin** y **Jetpack Compose**, con estética cálida de papel y tinta (*Paper & Slate*), personalización profunda para vertical y horizontal, widgets propios de música, reloj con efecto de profundidad y batería Bluetooth.

---

## Características principales

- **Escritorio flexible por orientación**
  - Cuadrículas configurables de forma independiente para modo vertical y horizontal (o sincronizadas).
  - Páginas personalizables con selección de pantalla principal predeterminada.
  - Fondos de pantalla propios con recorte/zoom integrado, opción de fondo independiente en horizontal, oscurecimiento graduable y desenfoque suave al volver al inicio (*elementos* o *pantalla completa*).

- **Dock dinámico**
  - Estilos predefinidos (*Tarjeta*, *Cristal flotante*, *Línea minimalista*) con control de opacidad, radio, borde, elevación y efecto cristal.
  - Dimensiones, ancho, elevación inferior y posición independientes en vertical y horizontal.
  - Carpetas separadoras anclables directamente en el dock y gesto opcional de doble toque para ocultar el escritorio.

- **Reloj con efecto de profundidad (*Depth Clock*)**
  - Reloj editorial que puede ocultarse detrás de elementos del fondo de pantalla.
  - Recorte automático y editor manual de precisión con borrador por goma (*Edit eraser mask*).
  - Tipografías, opacidad, formato 12/24 h y accesos directos configurables al tocar la hora o la fecha.

- **Widgets propios y del sistema**
  - **Widgets de música:** Horizontal, estante musical, barra compacta, carátula, controles, carátula + info y widget transparente personalizable (*Style & layout* con alineación e indicador *Now playing...*).
  - **Widget Bluetooth:** Muestra dispositivos conectados (auriculares, relojes, altavoces) y su nivel de batería, con alias e icono personalizables.
  - **Widgets de Android:** Soporte para redimensionar y enviar widgets al frente o detrás de los iconos.

- **Cajón de aplicaciones e iconos**
  - Orden alfabético A–Z o personalizado, carpetas en escritorio y cajón, y búsqueda instantánea (incluyendo apps ocultas).
  - Soporte para paquetes de iconos, formas adaptativas globales o por zona (Inicio / Dock / Cajón), etiquetas configurables y contadores de notificaciones personalizables en color y posición.

- **Detalles de experiencia**
  - Asistente inicial guiado (*Setup Guide*) en verde musgo para permisos, fondo, reloj y selección de apps.
  - Avisos flotantes de acciones (*Action notifications*) configurables en la parte superior o emergiendo desde el dock.
  - Bilingüe completo (**Español** / **English**) y temas **Claro**, **Oscuro** o **Automático**.

---

## Permisos opcionales

Herbarium funciona sin permisos intrusivos; cada permiso habilita únicamente funciones puntuales:

- **Acceso a notificaciones:** carátula y controles multimedia en los widgets de música, más contadores en iconos.
- **Dispositivos cercanos (Bluetooth):** detección de auriculares/accesorios y porcentaje de batería.
- **Accesibilidad:** doble toque para bloquear pantalla, deslizar hacia abajo para abrir notificaciones y captura limpia al editar la máscara del reloj.

---

## Compilación

### Requisitos
- JDK 21
- Android SDK (compileSdk 37 / minSdk 24)
- Gradle Wrapper incluido (`./gradlew`)

### Compilar APK Release localmente
```bash
./gradlew :app:assembleRelease
```

### GitHub Actions (Release automático)
El repositorio incluye `.github/workflows/build-release.yml`, que compila el APK en modo **release** en cada push a `main`/`master`, al crear un tag `v*` o manualmente desde la pestaña **Actions**.

Para firmar siempre con tu propia llave, agrega estos secretos en **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: tu archivo `.jks` codificado en Base64 (con alias `upload`)
- `STORE_PASSWORD`: contraseña del keystore
- `KEY_PASSWORD`: contraseña de la llave
