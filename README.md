# PetHealth

## Descripción

PetHealth es una aplicación Android pensada para apoyar en el cuidado y seguimiento de la salud de las mascotas.

La idea del proyecto es poder guardar en un solo lugar información importante de cada mascota, como sus vacunas, controles médicos y desparasitaciones, además de mantener sus datos principales organizados.

El proyecto se ha ido desarrollando de manera progresiva durante la asignatura de Programación Android, agregando nuevas funciones y mejorando su organización a medida que avanza el semestre.

## Estado del Avance 33

El Avance 33 incorpora la **integración inicial de Cloud Firestore para el perfil básico del usuario**, manteniendo SQLite como almacenamiento local principal.

La arquitectura actual queda así:

```text
Firebase Authentication
        ↓
Firebase UID
      ↙     ↘
 SQLite     Cloud Firestore
    ↓       usuarios/{firebase_uid}
usuario_id
    ↓
mascotas / vacunas / controles / desparasitaciones
```

El registro crea primero la cuenta en Firebase Authentication, guarda el usuario y su `firebase_uid` en SQLite y, después, crea el documento `usuarios/{firebase_uid}` en Firestore. El perfil en la nube contiene únicamente `uid`, `nombre`, `correo`, `fecha_creacion` y `ultima_actualizacion`.

Durante el Login, PetHealth mantiene la validación SQLite + Firebase Authentication + Firebase UID del Avance 32. Si el perfil Firestore todavía no existe, se crea de manera progresiva con la información local; si ya existe, se conserva `fecha_creacion` y se actualizan únicamente los datos básicos y `ultima_actualizacion`.

`VERSION_BD` se mantiene en 7. El `usuario_id` local continúa siendo la clave utilizada para mascotas, vacunas, controles y desparasitaciones. Estos datos, junto con las fotografías, siguen almacenándose localmente y todavía no se sincronizan con Firestore ni Firebase Storage.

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
- registrar y visualizar desparasitaciones;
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
- Cloud Firestore utilizado únicamente para el perfil básico del usuario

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

## Integración Firebase del Avance 33

PetHealth continúa utilizando el proyecto Firebase definitivo `pethealth-c81a9`. Firebase Authentication administra la identidad remota, mientras `firebase_uid` mantiene el vínculo entre la cuenta Firebase y el usuario de SQLite.

Cloud Firestore se incorpora únicamente con la colección `usuarios`. Cada perfil utiliza como ID del documento el Firebase UID:

```text
usuarios/{firebase_uid}
```

El documento almacena solo:

```text
uid
nombre
correo
fecha_creacion
ultima_actualizacion
```

Los timestamps de creación y actualización utilizan `FieldValue.serverTimestamp()`. No se almacenan contraseñas, hashes, tokens, fotografías ni información médica en Firestore.

Los usuarios provenientes del Avance 32 pueden completar su perfil Firestore al iniciar sesión correctamente. Si el documento ya existe, no se crea otro: se mantienen el mismo ID y `fecha_creacion`, actualizando únicamente los datos básicos y `ultima_actualizacion`.

Las reglas propuestas para este avance están documentadas en `docs/firebase/firestore_rules_avance33.txt` y limitan el acceso de cada usuario autenticado a su propio documento.

SQLite permanece en `VERSION_BD = 7` y continúa administrando localmente usuarios, mascotas, controles, vacunas y desparasitaciones. No se incorpora Firebase Storage ni Realtime Database. El siguiente avance previsto es el **Avance 34: sincronización inicial de mascotas con Cloud Firestore**.

## Instalación

1. Descargar o clonar el proyecto.
2. Abrir la carpeta en Android Studio.
3. Esperar que Gradle termine de sincronizar.
4. Ejecutar la aplicación en un emulador o dispositivo Android compatible.

## Autora

**Neiza Funes**

Proyecto desarrollado para la asignatura de Programación Android.
