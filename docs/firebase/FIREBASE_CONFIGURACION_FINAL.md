# Configuración final de Firebase - PetHealth

## Proyecto utilizado

- Proyecto Firebase: `pethealth-c81a9`
- Package Android: `com.example.pethealth`
- Archivo de configuración Android: `app/google-services.json`

## Servicios utilizados

PetHealth utiliza solamente:

- Firebase Authentication.
- Cloud Firestore.

En Firebase Authentication debe estar habilitado el método **Email/Password**. Cloud Firestore debe estar creado para el proyecto antes de probar la sincronización.

## Servicios no utilizados

La versión final no incorpora:

- Firebase Storage.
- Realtime Database.
- Analytics.
- Crashlytics.
- Cloud Messaging.
- Functions.
- Remote Config.
- Google Sign-In.

Las fotografías de mascotas continúan almacenándose localmente mediante `foto_path`.

## Estructura principal de Firestore

```text
usuarios/{firebase_uid}
└── mascotas/{mascota_id}
    ├── vacunas/{vacuna_id}
    ├── controles/{control_id}
    └── desparasitaciones/{desparasitacion_id}
```

Los IDs de mascotas, vacunas, controles y desparasitaciones provienen de SQLite. Firestore complementa el almacenamiento local y no reemplaza a SQLite como fuente principal de la aplicación.

## Reglas

Las reglas definitivas propuestas están en:

```text
docs/firebase/firestore_rules_final.txt
```

Deben publicarse manualmente desde Firebase Console. La condición principal limita el acceso al UID autenticado:

```text
request.auth != null
request.auth.uid == userId
```

## Verificación manual recomendada

1. Abrir Firebase Console y seleccionar `pethealth-c81a9`.
2. Revisar **Authentication → Sign-in method** y confirmar Email/Password habilitado.
3. Confirmar que Cloud Firestore esté creado.
4. Revisar y publicar manualmente `firestore_rules_final.txt` si corresponde.
5. Ejecutar PetHealth desde Android Studio y probar registro, login y sincronización.

Este documento no contiene contraseñas, tokens, API Keys ni secretos.
