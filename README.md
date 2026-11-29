# PetHealth

## Descripción

PetHealth es una aplicación Android pensada para apoyar en el cuidado y seguimiento de la salud de las mascotas.

La idea del proyecto es poder guardar en un solo lugar información importante de cada mascota, como sus vacunas, controles médicos y desparasitaciones, además de mantener sus datos principales organizados.

El proyecto se ha ido desarrollando de manera progresiva durante la asignatura de Programación Android, agregando nuevas funciones y mejorando su organización a medida que avanza el semestre.

## Estado del Avance 38

El Avance 38 realiza una **estabilización y auditoría técnica general de PetHealth** sobre la arquitectura ya completada en el Avance 37. SQLite continúa siendo el almacenamiento local principal y Cloud Firestore mantiene su función de sincronización complementaria.

La arquitectura actual queda así:

```text
Firebase Authentication
        ↓
Firebase UID
        ↓
Cloud Firestore
usuarios/{firebase_uid}
        ↓
mascotas/{mascota_id}
        ├── vacunas/{vacuna_id}
        ├── controles/{control_id}
        └── desparasitaciones/{desparasitacion_id}
```

En paralelo, SQLite conserva la estructura local `usuarios → mascotas → vacunas / controles / desparasitaciones`. Cada registro remoto utiliza el mismo ID generado por SQLite como ID de documento Firestore, evitando IDs aleatorios y duplicados.

Las operaciones continúan modificando primero SQLite. Firestore actúa como sincronización complementaria y los registros locales pueden completarse progresivamente cuando exista una sesión Firebase válida.

`VERSION_BD` permanece en 7. Las fotografías continúan exclusivamente locales mediante `foto_path`. No se incorpora Firebase Storage ni Realtime Database.

## Objetivo

El objetivo de PetHealth es crear una aplicación sencilla y fácil de utilizar que permita registrar mascotas y mantener ordenada información relacionada con sus cuidados.

Con la aplicación se busca facilitar el acceso a datos como vacunas, controles y desparasitaciones de cada mascota, manteniendo la información asociada al usuario que tiene la sesión iniciada.

## Funcionalidades actuales

Actualmente PetHealth permite:

- registrar usuarios e iniciar sesión;
- mantener una sesión de usuario;
- registrar mascotas;
- ver el detalle de cada mascota;
- editar la información de las mascotas;
- agregar una fotografía de la mascota utilizando la cámara;
- registrar, visualizar y editar controles;
- registrar, visualizar y editar vacunas;
- registrar, visualizar y eliminar desparasitaciones;
- guardar la información de forma local utilizando SQLite.

## Tecnologías utilizadas

- Java 17
- XML
- Android Studio
- Gradle Groovy
- SQLite
- SQLiteOpenHelper
- RecyclerView
- SharedPreferences
- ExecutorService
- Cámara del dispositivo para fotografías locales
- Hash de contraseñas mediante `PasswordUtils`
- Configuración de Firebase mediante Google Services y Firebase Android BoM
- Firebase Authentication utilizada en el registro e inicio de sesión
- Cloud Firestore utilizado para el perfil básico del usuario, mascotas, vacunas, controles médicos y desparasitaciones

## Requisitos

- minSdk 29
- compileSdk 35
- targetSdk 35
- Java 17

## Base de datos

PetHealth utiliza SQLite para guardar la información de forma local dentro de la aplicación.

La organización principal de la base de datos se apoya en:

```text
PetHealthContract → DatabaseHelper → SQLite
```

Actualmente se utilizan las siguientes tablas:

- `usuarios`
- `mascotas`
- `controles`
- `vacunas`
- `desparasitaciones`

De esta forma, cada usuario puede trabajar con sus mascotas y cada mascota puede mantener sus propios controles, vacunas y registros de desparasitación.

## Seguridad básica

Durante el desarrollo también se incorporaron algunas buenas prácticas básicas para cuidar mejor la información de la aplicación.

Entre ellas se encuentran:

- consultas SQLite parametrizadas;
- uso de `ContentValues` y `selectionArgs`;
- cierre de los objetos `Cursor` después de utilizarlos;
- almacenamiento de contraseñas mediante hash;
- manejo de la sesión mediante `SessionManager`;
- uso de `FLAG_SECURE` en las pantallas de inicio de sesión y registro;
- configuración de `allowBackup="false"`.

Estas medidas corresponden a mejoras básicas realizadas dentro del contexto académico del proyecto.

## Organización del proyecto

Para mantener el código más ordenado, las clases se encuentran separadas según la función que cumplen dentro de PetHealth.

```text
auth/              Inicio de sesión, registro y sesión
database/          Base de datos SQLite
model/             Modelos de datos
adapter/           Adaptadores utilizados en los listados
mascota/           Gestión de mascotas
control/           Controles médicos
vacuna/            Vacunas
desparasitacion/   Desparasitación
```

Esta organización permite encontrar de forma más sencilla las clases relacionadas con cada parte de la aplicación.

## Diagramas

### Diagrama de Navegación

El siguiente diagrama representa de manera general la navegación entre las principales pantallas de PetHealth.

![Diagrama de Navegación](./docs/diagramas/PetHealth_Diagrama_Navegacion.png)

### Modelo Entidad-Relación

El modelo muestra la estructura principal utilizada para organizar la información almacenada en SQLite.

![Modelo Entidad-Relación](./docs/diagramas/PetHealth_MER_SQLite.png)

El proyecto actual también incorpora el registro de desparasitaciones asociado a cada mascota.

## Integración Firebase y estabilización del Avance 38

PetHealth continúa utilizando el proyecto Firebase definitivo `pethealth-c81a9`. Firebase Authentication administra la identidad remota y `firebase_uid` mantiene el vínculo entre esa cuenta y el usuario local.

El perfil de usuario y las mascotas se mantienen en:

```text
usuarios/{firebase_uid}
usuarios/{firebase_uid}/mascotas/{mascota_id}
```

Las vacunas y los controles médicos continúan sincronizándose bajo cada mascota:

```text
usuarios/{firebase_uid}/mascotas/{mascota_id}/vacunas/{vacuna_id}
usuarios/{firebase_uid}/mascotas/{mascota_id}/controles/{control_id}
```

Las desparasitaciones, incorporadas en el Avance 37, se mantienen bajo la misma mascota:

```text
usuarios/{firebase_uid}/mascotas/{mascota_id}/desparasitaciones/{desparasitacion_id}
```

Cada desparasitación utiliza su ID SQLite como ID del documento y sincroniza únicamente `id`, `mascota_id`, `producto`, `fecha`, `proxima_fecha`, `observacion` y `ultima_actualizacion`. `mascotaNombre` continúa utilizándose solo para la interfaz local y no se guarda en Firestore.

SQLite sigue siendo la fuente principal para registrar, listar y eliminar desparasitaciones. `DesparasitacionActivity` permite completar progresivamente documentos remotos faltantes sin depender de Internet para mostrar la información local. PetHealth no incorpora una pantalla de edición para desparasitaciones, por lo que este avance no inventa esa funcionalidad.

Al eliminar una mascota, `MascotaFirestoreHelper` elimina primero sus vacunas, controles y desparasitaciones remotas para evitar subcolecciones huérfanas antes de borrar el documento de la mascota.

Las reglas propuestas se encuentran en `docs/firebase/firestore_rules_avance37.txt` y restringen el acceso al perfil, mascotas, vacunas, controles y desparasitaciones al Firebase UID autenticado.

`VERSION_BD` permanece en 7. Las fotografías continúan siendo locales mediante `foto_path`. No se incorpora Firebase Storage ni Realtime Database. Durante el Avance 38 también se reforzó la coherencia entre la sesión local y Firebase UID al entrar a la aplicación, y se revisó el ciclo de vida de las pantallas que utilizan `ExecutorService`. El detalle de la auditoría se encuentra en `docs/AUDITORIA_AVANCE38.md`.

El siguiente y último avance previsto es el **Avance 39: documentación, validación final y entrega definitiva de PetHealth**.

## Instalación

1. Descargar o clonar el proyecto.
2. Abrir la carpeta en Android Studio.
3. Esperar que Gradle termine de sincronizar.
4. Ejecutar la aplicación en un emulador o dispositivo Android compatible.

## Autora

**Neiza Funes**

Proyecto desarrollado para la asignatura de Programación Android.
