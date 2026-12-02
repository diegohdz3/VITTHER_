# VITTHER — Tu Museo Personal de Coleccionismo

**Materia:** Desarrollo de Aplicaciones Móviles  
**Autor:** Diego Cortés Hernández  
**Identificador de aplicación (`applicationId`):** `com.diego.vitther`  
**Versión oficial (`versionName` / `versionCode`):** `26.3.0` (`versionCode = 6`, esquema `AA.M.m`)  
**Tecnologías:** Kotlin · Jetpack Compose (Material 3) · Arquitectura MVVM · Room · Coroutines & StateFlow ·Sensores 3D (`SensorManager`) · TextToSpeech · WorkManager · Firebase Realtime Database · Google Gemini Vision API · Jikan REST API v4

---

## 1. Descripción del Proyecto

**VITTHER** es una aplicación nativa para Android concebida como un **museo privado, curado e interactivo de figuras de colección**. En lugar de funcionar como una hoja de inventario convencional, dignifica cada pieza con:

- **Inicio · Vitrina Louvre 3D y Modo Exhibición:** Carrusel de nichos arqueados iluminados con perspectiva 3D y reflejo de cristal reactivo al **giroscopio**, además de un **Modo Exhibición** a pantalla completa para contemplación ambiental continua.
- **Acceso con Cuenta de Google y VITTHER Cloud:** Inicio de sesión con transición animada de portal del Louvre, vinculación de museo por usuario y respaldo/restauración en la nube con fotografías incluidas.
- **Colección en 3 dimensiones (Museo, Bodega y Estantes Reales):**
  - **Museo:** Salas numeradas por franquicia con marcos personalizables.
  - **Bodega (Cava de Vinos):** Racks subterráneos con etiquetas de cosecha por año.
  - **Mapa de Estantes Reales:** Constructor visual de vitrinas físicas por pisos y posiciones que actualiza automáticamente la ubicación exacta de cada figura.
- **Curador IA con Cámara:** Escáner visual impulsado por **Gemini Vision (`gemini-2.5-flash`)** con respaldo en **Jikan REST API**, capaz de identificar personaje, franquicia, línea/fabricante, edición limitada, valor estimado y redactar una reseña curatorial lista para audioguía.
- **Cédula Oficial, Modo Contemplar y Cápsulas de Tiempo:** Escenario con iluminación cenital, zoom táctil, narración por voz (`TextToSpeech`), exportación de certificado individual en PDF y cápsulas del tiempo notificadas con `WorkManager`.
- **Wishes:** Seguimiento de preventas (*Por llegar*) con cuenta regresiva y vitrinas numeradas para piezas *Deseadas*.
- **Historia y Recorridos Compartibles Multi-Formato:** Creación de boletos de recorrido guiado con voz (1.0× / 1.25×), navegación por gestos (*swipe*), curación rápida y exportación inmediata como **Póster HD (`.jpg`)**, **Catálogo Multi-Página (`.pdf`)**, **Museo Web Interactivo Offline (`.html`)** o **Link / Código VITTHER** de solo lectura.
- **Museo Web Interactivo (`docs/index.html`):** Visor web con estética negra y dorada que permite a cualquier invitado recorrer una exposición compartida desde Chrome o Safari sin instalar la aplicación.

---

## 2. Arquitectura MVVM y Estructura de Paquetes

El proyecto implementa el patrón arquitectónico **Model–View–ViewModel (MVVM)** con flujo unidireccional de datos (**UDF**) e inyección manual de dependencias:

```text
UI (Jetpack Compose)  ── Eventos / Acciones ──▶  ViewModel (StateFlow / UiState)
       ▲                                                  │
       │                                                  ▼
 Estado Reactivo                               Domain UseCases / Validadores
       │                                                  │
       └──────────────  Repositories  ◀───────────────────┘
                        ├── Local: Room (PiezaDao, CapsulaDao, WishDao) + FotoStore + SharedPreferences
                        └── Remote: VittherRemoteApiClient (Jikan API + Firebase RTDB) + CuradorIaClient (Gemini Vision)
```

### Distribución de paquetes (`com.diego.vitther`)

| Paquete / Ruta | Responsabilidad |
| :--- | :--- |
| `core/common` | Contenedor de estados reactivos (`ResourceState`) y utilidades transversales. |
| `core/ui/theme` | Tokens cromáticos y tipográficos del sistema de diseño oscuro de museo (`VittherDesignSystem`). |
| `data/auth` | Gestión de cuentas de curador e inicio de sesión con Google (`VittherAuthManager`). |
| `data/local` | Base de datos **Room** (`VittherDatabase`), entidades (`PiezaEntity`, `CapsulaEntity`, `WishEntity`), DAOs, `Converters` y `SeedData`. |
| `data/media` | Almacenamiento privado de fotografías (`FotoStore`) en `filesDir/fotos` con compresión JPEG, corrección EXIF y codificación Base64. |
| `data/notifications` | Programación y disparo de avisos de apertura de cápsulas con **WorkManager** (`CapsulaWorker`, `CapsulaNotifier`). |
| `data/remote/api` | Clientes HTTP REST: `VittherRemoteApiClient` (Jikan v4 + Firebase RTDB) y `CuradorIaClient` (Google Gemini Vision). |
| `data/remote/dto` | DTOs serializables (`JikanCharacterDto`, `RespaldoFirebaseDto`, `ColeccionCompartidaDto`, `PiezaCloudDto`, `CapsulaCloudDto`, `WishCloudDto`). |
| `data/repository` | Repositorios (`PiezaRepository`, `CapsulaRepository`, `WishRepository`, `CatalogoRemotoRepository`). |
| `di` | Contenedor central de dependencias (`AppContainer`). |
| `domain` | Reglas de negocio puras, validadores (`ValidacionPieza`), manejo de fechas (`Fechas`), estados e hitos (`Hito`). |
| `integration` | Cámara/Galería con `FileProvider`, exportador de certificados (`CedulaPdfExporter`) y exportador multi-formato (`ColeccionShareExporter`). |
| `navigation` | Grafo de navegación tipado (`VittherNavHost`, `Routes`, `Destino`) con transiciones fluidas. |
| `ui/components` | Componentes reutilizables (`VittherLogo`, `PiezaCarouselCard`, `SensorVitrina3D`, `OnboardingModuloBanner`, `VittherNavigationBar`). |
| `ui/screens/*` | Módulos de interfaz (`auth`, `home`, `coleccion`, `wishes`, `historia`, `perfil`). |
| `docs/index.html` | Visor del **Museo Web Interactivo** para explorar exposiciones compartidas en navegadores web. |

---

## 3. Integración de Servicios y APIs REST

1. **Catálogo Externo de Coleccionismo — Jikan REST API v4**
   - `GET https://api.jikan.moe/v4/characters?q={consulta}&limit=5&order_by=favorites&sort=desc`
   - Autocompletado de personajes, franquicias y reseñas en `RegistroScreen`.
2. **Escáner Visual Inteligente — Google Gemini Vision REST API**
   - `POST https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent`
   - Análisis multimodal de fotografías para sugerir ficha técnica completa y nota curatorial; la clave API del usuario se almacena localmente en `SharedPreferences` y nunca se incluye en el código fuente.
3. **Respaldo Cloud y Exposiciones Compartidas — Firebase Realtime Database REST API**
   - `/museos/usuarios/{uid}.json`: sincronización y restauración completa de piezas, cápsulas, wishes y fotografías por cuenta.
   - `/exposiciones/{codigo}.json`: publicación de salas, recorridos o museos completos en modo **solo lectura** (omitiendo montos económicos privados).

---

## 4. Seguridad, Control de Versiones y Protección de Credenciales

- **Ramas del repositorio:**
  - `main`: cascarón estructural del proyecto y presentación general.
  - `develop`: rama principal de integración con la totalidad del código fuente verificado.
  - `feature/*`: ramas modulares por funcionalidad.
- **Versionado y Releases:** esquema `AA.M.m` → versión final identificada con el tag **`v26.3.0`** (`versionCode = 6`).
- **Protección de secretos (`.gitignore`):**
  - Los almacenes de llaves privadas (`*.jks`, `*.keystore`, `*.p12`, `keystore/`), archivos de contraseñas (`keystore.properties`), propiedades locales (`local.properties`) y binarios compilados (`*.apk`, `*.aab`, `entregables/`) están excluidos del control de versiones.
  - Se incluye `keystore.properties.example` únicamente como plantilla estructural sin credenciales reales.

---

## 5. Compilación, Pruebas y Empaquetado Firmado (Release)

### Requisitos del entorno
- Android Studio Ladybug / Meerkat o superior · JDK 11+ · Android SDK 37 (`minSdk = 26`).

### 1. Ejecutar pruebas unitarias
```powershell
.\gradlew.bat testDebugUnitTest
```

### 2. Configurar firma digital (`keystore.properties`)
Copia `keystore.properties.example` a `keystore.properties` en la raíz del proyecto e indica la ruta de tu KeyStore `.jks` y tus credenciales privadas.

### 3. Generar APK y AAB firmados en modo Release
```powershell
.\gradlew.bat assembleRelease bundleRelease
```
- **APK firmado:** `app/build/outputs/apk/release/app-release.apk`
- **AAB firmado:** `app/build/outputs/bundle/release/app-release.aab`

### 4. Verificar firma digital
```powershell
apksigner verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
jarsigner -verify -verbose -certs app\build\outputs\bundle\release\app-release.aab
```
