# PetHealth

## Descripción

PetHealth es una aplicación Android pensada para apoyar en el cuidado y seguimiento de la salud de las mascotas.

La idea del proyecto es poder guardar en un solo lugar información importante de cada mascota, como sus vacunas, controles médicos y desparasitaciones, además de mantener sus datos principales organizados.

El proyecto se ha ido desarrollando de manera progresiva durante la asignatura de Programación Android, agregando nuevas funciones y mejorando su organización a medida que avanza el semestre.

## Estado del Avance 34

El Avance 34 incorpora la **sincronización inicial de mascotas con Cloud Firestore**, manteniendo SQLite como almacenamiento local principal.

La arquitectura actual queda así:

```text
Firebase Authentication
        ↓
Firebase UID
      ↙     ↘
 SQLite     Cloud Firestore
    ↓       usuarios/{firebase_uid}
usuario_id          ↓
    ↓          mascotas/{mascota_id}
mascotas
    ↓
vacunas / controles / desparasitaciones
```

El perfil `usuarios/{firebase_uid}` incorporado en el Avance 33 se mantiene. En este avance, cada mascota local se representa también en `usuarios/{firebase_uid}/mascotas/{mascota_id}`, utilizando el mismo ID generado por SQLite para evitar duplicados.

Registrar, editar y eliminar una mascota continúa modificando primero SQLite. Solo después de una operación local correcta se solicita la sincronización equivalente en Firestore. Al abrir Mis Mascotas, las mascotas locales también pueden sincronizarse progresivamente para completar documentos remotos faltantes.

`VERSION_BD` se mantiene en 7 y `usuario_id` continúa siendo la relación local principal. Vacunas, controles, desparasitaciones y fotografías permanecen exclusivamente locales. `foto_path` no se envía a Firestore y todavía no se incorpora Firebase Storage.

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
- Cloud Firestore utilizado para el perfil básico del usuario y la sincronización de mascotas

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

## Integración Firebase del Avance 34

PetHealth continúa utilizando el proyecto Firebase definitivo `pethealth-c81a9`. Firebase Authentication administra la identidad remota y `firebase_uid` mantiene el vínculo entre esa cuenta y el usuario local.

El perfil de usuario se conserva en:

```text
usuarios/{firebase_uid}
```

La sincronización de mascotas utiliza una subcolección identificada con el ID local de SQLite:

```text
usuarios/{firebase_uid}/mascotas/{mascota_id}
```

Cada documento de mascota contiene únicamente los datos básicos existentes en el modelo local: `id`, `usuario_id`, `nombre`, `especie`, `edad` y `raza`. La ruta `foto_path` y los archivos de fotografía permanecen locales.

SQLite sigue siendo la fuente principal para el CRUD y la interfaz. Firestore se actualiza después de una operación local correcta y Mis Mascotas realiza una sincronización progresiva de los registros locales, utilizando siempre el mismo `mascota_id` para no crear duplicados.

Las reglas propuestas se encuentran en `docs/firebase/firestore_rules_avance34.txt` y restringen el acceso tanto al perfil como a las mascotas al Firebase UID autenticado.

`VERSION_BD` permanece en 7. Vacunas, controles y desparasitaciones todavía no se sincronizan. No se incorpora Firebase Storage ni Realtime Database. El siguiente avance previsto es el **Avance 35: sincronización de vacunas con Cloud Firestore**.

## Instalación

1. Descargar o clonar el proyecto.
2. Abrir la carpeta en Android Studio.
3. Esperar que Gradle termine de sincronizar.
4. Ejecutar la aplicación en un emulador o dispositivo Android compatible.

## Autora

**Neiza Funes**

Proyecto desarrollado para la asignatura de Programación Android.
