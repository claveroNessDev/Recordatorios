# Recordatorios — Actividad 3 (Programación Mobile)

App Android de recordatorios con persistencia local (Room y DataStore), repositorio
local-first, sincronización con un servicio remoto (Retrofit y OkHttp) y funcionamiento sin conexión.

## Requisitos

- Android Studio (probado con Android Gradle Plugin 9.5.1 y Kotlin 2.2.10)
- JDK 17 o superior (incluido en Android Studio)
- Emulador o dispositivo con Android 8.0 o superior (minSdk 26). Probado en un emulador
  Medium Phone con Android 17 (arm64)
- Node.js 18 o superior, para el servidor simulado (probado con Node 24)

## 1. Configurar

1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Copiar el contenido de `local.properties.example` al final de `local.properties`
   (Android Studio crea este archivo al abrir el proyecto):

   ```properties
   api.baseUrl=http://10.0.2.2:3000/
   ```

   `10.0.2.2` es la dirección con la que el emulador ve al computador anfitrión.
   En un teléfono físico, usar la IP local del computador (por ejemplo `http://192.168.1.20:3000/`).
   Si la línea no se agrega, la app usa `http://10.0.2.2:3000/` por defecto.

## 2. Encender el servidor simulado

```bash
cd servidor-simulado
npm install
node server.js
```

El servidor queda en `http://localhost:3000` y guarda los datos en `datos.json`.

Endpoints: `GET /recordatorios`, `GET /recordatorios/{id}`, `PUT /recordatorios/{id}`
(crea o reemplaza; repetirlo no duplica) y `DELETE /recordatorios/{id}`.

### Simular fallas

```bash
curl -X PUT http://localhost:3000/simulacion/error500   # responde 500 a todo
curl -X PUT http://localhost:3000/simulacion/lento      # responde a los 25 s (timeout en la app)
curl -X PUT http://localhost:3000/simulacion/normal     # vuelve a responder bien
```

Para probar la falta de conexión: activar el modo avión en el emulador, o apagar el servidor.

## 3. Compilar y ejecutar la app

1. Elegir el emulador o dispositivo en la barra superior de Android Studio.
2. Presionar **Run 'app'**.
3. En Android 17 o superior, la app pide el permiso de **red local**
   (`ACCESS_LOCAL_NETWORK`). Hay que **aceptarlo** para que pueda conectarse al servidor.
   Si se rechaza, la app sigue funcionando con los datos guardados en el teléfono.

## Estructura

```
app/src/main/java/com/reyesclavero/recordatorios/
├── data/
│   ├── local/          Room: entidad, DAO, base de datos y mapeadores
│   ├── remote/         Retrofit: DTO, API, cliente y fuente remota con errores tipados
│   ├── preferencias/   DataStore: preferencias del usuario
│   └── RecordatorioRepositoryLocalFirst.kt   coordina Room y el servidor
├── domain/             modelos, interfaces de repositorio, validaciones y filtros
├── di/                 ContenedorApp: crea una sola instancia de cada pieza
├── navigation/         rutas tipadas y grafo de navegación
└── ui/                 pantallas (listado, creación, detalle, ajustes) y ViewModels
servidor-simulado/      servicio remoto simulado (Node.js + Express)
```

## Notas

- `local.properties`, `node_modules/` y `datos.json` no se incluyen en el repositorio.
- Las preferencias (tema, mostrar completados y orden) se guardan con DataStore; los
  recordatorios, con Room.