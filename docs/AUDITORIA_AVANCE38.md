# Auditoría técnica - PetHealth Avance 38

## Objetivo

El Avance 38 se utiliza para estabilizar y revisar técnicamente PetHealth sin agregar nuevas funcionalidades ni cambiar la arquitectura definida en los avances anteriores. SQLite continúa siendo la fuente local principal y Firebase se mantiene como complemento para autenticación y sincronización.

## Alcance revisado

Se revisaron de forma estática los siguientes componentes:

- Firebase Authentication y vínculo mediante Firebase UID.
- Sesión local administrada por `SessionManager`.
- SQLite mediante `DatabaseHelper` y `PetHealthContract`.
- CRUD de mascotas, vacunas y controles.
- Registro, listado y eliminación de desparasitaciones.
- `MascotaFirestoreHelper`, `VacunaFirestoreHelper`, `ControlFirestoreHelper` y `DesparasitacionFirestoreHelper`.
- Sincronización progresiva de información local hacia Firestore.
- Eliminación remota de subcolecciones al borrar una mascota.
- Uso de `ExecutorService` y retorno al hilo principal.
- AndroidManifest, permisos, `exported` y `allowBackup`.
- Recursos XML y referencias `R`.
- Dependencias Firebase y `google-services.json`.
- Logs potencialmente sensibles.

## Correcciones realizadas

### 1. Coherencia de sesión local y Firebase UID

Se detectó que `MainActivity`, `LoginActivity` e `InicioActivity` comprobaban la existencia de una sesión local y de un usuario Firebase, pero no verificaban siempre que ambas identidades correspondieran al mismo Firebase UID.

Se reforzó el ingreso automático para exigir la coincidencia entre:

```text
SessionManager.usuario_id
        ↓
usuarios.firebase_uid (SQLite)
        ↕
FirebaseAuth.currentUser.uid
```

Si existe una inconsistencia, se cierra la sesión local y la sesión Firebase antes de volver al Login. Esto evita continuar con una combinación incoherente de usuario local y usuario remoto.

### 2. Ciclo de vida en ControlesActivity

`ControlesActivity` utilizaba `ExecutorService` y `Handler`, pero dos actualizaciones de interfaz podían ejecutarse después de que la Activity estuviera terminando o destruida.

Se agregaron comprobaciones con:

```java
isFinishing() || isDestroyed()
```

antes de modificar la interfaz o iniciar una nueva recarga desde esos callbacks.

## SQLite

Validación estática realizada:

- `VERSION_BD = 7`.
- Tablas mantenidas: `usuarios`, `mascotas`, `vacunas`, `controles` y `desparasitaciones`.
- No se agregó una migración nueva.
- No se detectaron instrucciones `DROP TABLE`.
- Los cursores abiertos en `DatabaseHelper` mantienen su cierre correspondiente.
- La lógica Firebase continúa separada de `DatabaseHelper`.

## Firebase y Firestore

Se mantiene la estructura:

```text
usuarios/{firebase_uid}
└── mascotas/{mascota_id}
    ├── vacunas/{vacuna_id}
    ├── controles/{control_id}
    └── desparasitaciones/{desparasitacion_id}
```

Los helpers utilizan IDs locales como IDs de documento y no se detectó uso de `.add()` para generar IDs aleatorios en estas entidades.

Las reglas propuestas del Avance 37 fueron revisadas y mantienen la restricción principal:

```text
request.auth != null
request.auth.uid == userId
```

No fue necesario modificar su estructura durante esta auditoría.

## Eliminación de mascota

`MascotaFirestoreHelper` conserva la eliminación remota en el siguiente orden:

```text
vacunas/*
+
controles/*
+
desparasitaciones/*
↓
documento mascota
```

Esto evita dejar las subcolecciones conocidas del proyecto sin su documento de mascota.

## ExecutorService y ciclo de vida

Se detectaron cinco `ExecutorService` de un solo hilo y cinco llamadas correspondientes a `shutdown()`.

Las pantallas principales que cargan datos en segundo plano protegen las actualizaciones tardías de UI. En este avance se completó esa protección en `ControlesActivity`.

## AndroidManifest y seguridad

Validación estática:

- Permiso `INTERNET`.
- Permiso `CAMERA`.
- Cámara declarada con `android:required="false"`.
- `android:allowBackup="false"`.
- `MainActivity` exportada por ser launcher.
- 15 Activities internas con `exported="false"`.
- `FLAG_SECURE` se mantiene en Login y Registro.
- No se detectaron llamadas `Log.d`, `Log.i`, `Log.e`, `System.out.println` ni `printStackTrace` en el código Java actual.

## Recursos Android

Validación estática realizada:

- 31 archivos XML/Manifest analizados correctamente.
- Sin referencias faltantes a `R.string`.
- Sin referencias faltantes a IDs propios del proyecto.
- Sin referencias faltantes a drawables o colores propios del proyecto.
- Las referencias `android.R.layout.simple_spinner_item` y `android.R.layout.simple_spinner_dropdown_item` corresponden a recursos del sistema Android, no a recursos faltantes del proyecto.

## Firebase configurado

Se comprobó estáticamente:

```text
project_id: pethealth-c81a9
package_name: com.example.pethealth
Firebase Authentication: presente
Cloud Firestore: presente
Firebase Storage: no utilizado
Realtime Database: no utilizado
```

También se mantienen las versiones definidas por el proyecto:

```text
AGP 8.7.3
Google Services 4.6.0
Firebase BoM 35.2.0
Java 17
compileSdk 35
targetSdk 35
minSdk 29
```

## Validado estáticamente

- Estructura del proyecto y paquetes.
- XML y Manifest.
- Referencias principales de recursos.
- Configuración Firebase.
- Dependencias Firebase permitidas.
- Versión y estructura SQLite.
- Helpers Firestore y rutas principales.
- Ausencia de Firebase Storage y Realtime Database.
- Ausencia de edición inventada para desparasitaciones.
- Coherencia básica de sesión local/Firebase después de las correcciones del Avance 38.

## Intento de compilación en el entorno de trabajo

Se ejecutó:

```text
./gradlew assembleDebug
```

El wrapper intentó descargar Gradle 8.9, pero el entorno no pudo resolver `services.gradle.org` (`UnknownHostException`). El proceso se detuvo antes de evaluar o compilar el proyecto, por lo que no se declara `BUILD SUCCESSFUL` ni se modifican versiones para intentar resolver una limitación de red externa.

## Requiere prueba manual

Estas pruebas deben realizarse en Android Studio, emulador/dispositivo y Firebase Console:

- `Gradle Sync` y `assembleDebug` si el entorno dispone de acceso a dependencias.
- Registro real con Email/Password.
- Login y logout reales.
- Cambio entre dos usuarios diferentes.
- CRUD completo de mascotas.
- CRUD de vacunas y cambio de mascota.
- CRUD de controles y próximos controles.
- Registrar/listar/eliminar desparasitaciones.
- Sincronización real con Firestore.
- Funcionamiento sin conexión y resincronización posterior.
- Publicación manual de reglas Firestore.
- Cámara y fotografías locales en un dispositivo compatible.

## Próximo avance

El Avance 38 no corresponde todavía a la entrega definitiva. El siguiente y último avance será:

**Avance 39 - Documentación, validación final y entrega definitiva de PetHealth.**
