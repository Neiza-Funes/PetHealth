# PetHealth

## 1. Nombre del proyecto

**PetHealth** es una aplicación Android académica para organizar información básica de salud y cuidado de mascotas.

## 2. Descripción

La aplicación permite que cada usuario mantenga sus mascotas y registros de vacunas, controles médicos y desparasitaciones. El proyecto combina SQLite para el almacenamiento local principal con Firebase Authentication para la identidad remota y Cloud Firestore como sincronización complementaria.

## 3. Objetivo

El objetivo es facilitar el registro y consulta de información relevante de las mascotas mediante una aplicación sencilla, manteniendo los datos asociados al usuario que tiene la sesión iniciada y conservando funcionamiento local mediante SQLite.

## 4. Estado final

**Estado Final - Avance 39**

PetHealth se encuentra en su versión final académica. El Avance 38 realizó la estabilización técnica y el Avance 39 completa la documentación, validación estática, reglas Firestore definitivas y preparación de entrega.

La base SQLite permanece en:

```text
VERSION_BD = 7
```

No se agregan nuevas tablas, pantallas ni funcionalidades en este avance.

## 5. Funcionalidades

### Usuarios

- Registro.
- Login.
- Logout.
- Firebase Authentication con Email/Password.
- Vinculación mediante Firebase UID.
- Perfil básico en Cloud Firestore.

### Mascotas

- Registrar.
- Listar.
- Ver detalle.
- Editar.
- Eliminar.
- Fotografía local.
- Sincronización con Firestore.

### Vacunas

- Registrar.
- Listar.
- Editar.
- Eliminar.
- Cambio de mascota durante la edición.
- Sincronización progresiva con Firestore.

### Controles médicos

- Registrar.
- Listar.
- Editar.
- Eliminar.
- Consultar próximos controles.
- Cambio de mascota durante la edición.
- Sincronización progresiva con Firestore.

### Desparasitaciones

- Registrar.
- Listar.
- Eliminar.
- Sincronización progresiva con Firestore.

PetHealth no incorpora edición de desparasitaciones en esta versión.

## 6. Tecnologías

- Java 17.
- XML.
- Android Studio.
- Gradle Groovy.
- AGP 8.7.3.
- minSdk 29.
- compileSdk 35.
- targetSdk 35.
- SQLite / SQLiteOpenHelper.
- RecyclerView.
- SharedPreferences mediante `SessionManager`.
- ExecutorService.
- Cámara para fotografías locales.
- Google Services 4.6.0.
- Firebase Android BoM 35.2.0.
- Firebase Authentication.
- Cloud Firestore.

No se utilizan Firebase Storage ni Realtime Database.

## 7. Arquitectura

PetHealth mantiene una arquitectura híbrida sencilla:

```text
Firebase Authentication
        ↓
Firebase UID
      ↙     ↘
 SQLite     Cloud Firestore
    ↓       usuarios/{uid}
usuario_id       ↓
    ↓       mascotas/{mascota_id}
mascotas         ├── vacunas/{vacuna_id}
├── vacunas      ├── controles/{control_id}
├── controles    └── desparasitaciones/{desparasitacion_id}
└── desparasitaciones
```

SQLite continúa siendo la fuente local principal. Firestore complementa la información mediante sincronización remota y utiliza los mismos IDs generados localmente.

## 8. SQLite

La base local utiliza las tablas:

```text
usuarios
mascotas
vacunas
controles
desparasitaciones
```

Las relaciones locales se basan en `usuario_id` y `mascota_id`. Firebase UID no reemplaza estas relaciones, sino que vincula la cuenta remota con el usuario local.

La versión final mantiene `VERSION_BD = 7` sin migraciones nuevas en el Avance 39.

## 9. Firebase Authentication

El registro crea la cuenta mediante Firebase Authentication y vincula el Firebase UID con el usuario SQLite. El inicio de sesión valida las credenciales locales y Firebase antes de establecer `SessionManager`.

El cierre de sesión combina:

```text
SessionManager.cerrarSesion()
+
FirebaseAuth.signOut()
```

El método de autenticación utilizado es **Email/Password**.

## 10. Firebase UID

El campo local `usuarios.firebase_uid` mantiene la relación entre Firebase Authentication y SQLite:

```text
FirebaseAuth.currentUser.uid
        ↕
usuarios.firebase_uid
        ↓
usuarios.id
        ↓
mascotas.usuario_id
```

Las entradas principales de la aplicación comprueban que la sesión local y Firebase correspondan al mismo UID antes de continuar.

## 11. Cloud Firestore

Firestore se utiliza para sincronizar:

- perfil básico del usuario;
- mascotas;
- vacunas;
- controles médicos;
- desparasitaciones.

Si una operación local es correcta y la sincronización remota falla, el dato SQLite se conserva. La aplicación continúa utilizando SQLite para mostrar la información local.

## 12. Estructura Firestore

```text
usuarios/{firebase_uid}
└── mascotas/{mascota_id}
    ├── vacunas/{vacuna_id}
    ├── controles/{control_id}
    └── desparasitaciones/{desparasitacion_id}
```

Los IDs de documentos provienen de SQLite. Los helpers no utilizan IDs aleatorios para estas entidades.

Al eliminar una mascota se eliminan primero sus subcolecciones conocidas de vacunas, controles y desparasitaciones antes de eliminar el documento de la mascota.

## 13. Seguridad

Dentro del alcance académico se mantienen:

- hash de contraseñas mediante `PasswordUtils`;
- consultas SQLite parametrizadas;
- `ContentValues` y `selectionArgs`;
- sesión mediante `SessionManager`;
- validación de Firebase UID;
- `FLAG_SECURE` en Login y Registro;
- `android:allowBackup="false"`;
- `MainActivity` como única Activity exportada;
- Activities internas con `exported="false"`;
- reglas Firestore limitadas al UID autenticado.

No se almacenan contraseñas ni tokens en Firestore.

## 14. Fotografías locales

Las fotografías de mascotas permanecen exclusivamente locales mediante:

```text
foto_path
```

No se implementa Firebase Storage ni sincronización de fotografías.

## 15. Organización del proyecto

```text
auth/              Login, registro, contraseña y sesión
adapter/           Adapters de listados
database/          PetHealthContract y DatabaseHelper
model/             Modelos de datos
mascota/           Gestión de mascotas y sincronización
vacuna/            Gestión de vacunas y sincronización
control/           Gestión de controles y sincronización
desparasitacion/   Gestión de desparasitaciones y sincronización
```

Los accesos Firestore permanecen separados de `DatabaseHelper` mediante helpers específicos.

## 16. Diagramas

### Navegación

![Diagrama de Navegación](./docs/diagramas/PetHealth_Diagrama_Navegacion.png)

### Modelo Entidad-Relación SQLite

![Modelo Entidad-Relación](./docs/diagramas/PetHealth_MER_SQLite.png)

El MER representa la estructura local SQLite. Firestore se documenta de forma separada porque funciona como sincronización complementaria.

## 17. Configuración Firebase

Proyecto definitivo:

```text
project_id: pethealth-c81a9
package_name: com.example.pethealth
```

El archivo `app/google-services.json` debe permanecer dentro del módulo `app`.

La guía final se encuentra en:

```text
docs/firebase/FIREBASE_CONFIGURACION_FINAL.md
```

## 18. Firestore Rules

Las reglas definitivas propuestas están en:

```text
docs/firebase/firestore_rules_final.txt
```

Restringen el acceso bajo `usuarios/{userId}` al Firebase UID autenticado. Su publicación debe realizarse manualmente desde Firebase Console.

También se conservan las reglas históricas de los Avances 33 al 37 para documentar el desarrollo progresivo.

## 19. Instalación

1. Extraer `PetHealth_Avance39.zip`.
2. Abrir la carpeta `PetHealth_Avance39` en Android Studio.
3. Confirmar acceso a Internet para descargar Gradle y dependencias la primera vez.
4. Ejecutar Gradle Sync.
5. Confirmar que `app/google-services.json` corresponde a `pethealth-c81a9` y `com.example.pethealth`.
6. En Firebase Console, habilitar Authentication con Email/Password y verificar Cloud Firestore.
7. Revisar y publicar manualmente las reglas finales si corresponde.
8. Compilar y ejecutar en un emulador o dispositivo Android compatible.

## 20. Validación

El proyecto incluye:

```text
docs/AUDITORIA_AVANCE38.md
docs/CHECKLIST_FINAL.md
docs/VALIDACION_FINAL_AVANCE39.md
```

La documentación diferencia entre validaciones realizadas estáticamente y pruebas que requieren Android Studio, un dispositivo/emulador o Firebase Console.

## 21. Limitaciones

- Las fotografías son locales y no se sincronizan entre dispositivos.
- No se utiliza Firebase Storage.
- No se utiliza Realtime Database.
- No existe edición de desparasitaciones en la versión actual.
- Las reglas Firestore deben publicarse manualmente.
- Las pruebas reales de compilación y Firebase dependen de disponer de Internet y del proyecto Firebase correctamente configurado.

## 22. Autora

**Neiza Funes**

Proyecto académico desarrollado para la asignatura de Programación Android.
