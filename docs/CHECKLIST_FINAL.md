# Checklist final de entrega - PetHealth Avance 39

Este checklist separa lo que pudo comprobarse directamente sobre los archivos del proyecto de las pruebas que requieren Android Studio, un emulador/dispositivo o Firebase Console.

## Validado estáticamente

- [x] `VERSION_BD = 7`.
- [x] No existe migración nueva para el Avance 39.
- [x] No se detectaron instrucciones `DROP TABLE`.
- [x] Firebase Authentication está integrado en el proyecto.
- [x] Cloud Firestore está integrado en el proyecto.
- [x] Firebase Storage está ausente.
- [x] Realtime Database está ausente.
- [x] `app/google-services.json` corresponde a `pethealth-c81a9`.
- [x] El package configurado es `com.example.pethealth`.
- [x] AGP 8.7.3 se mantiene.
- [x] Google Services 4.6.0 se mantiene.
- [x] Firebase BoM 35.2.0 se mantiene.
- [x] Java 17 se mantiene.
- [x] `compileSdk 35`, `targetSdk 35` y `minSdk 29` se mantienen.
- [x] 31 archivos Java revisados estáticamente.
- [x] 31 archivos XML/Manifest analizados sin errores estructurales.
- [x] No se detectaron referencias faltantes a recursos propios (`R.string`, `R.id`, `R.color`, `R.drawable`, `R.layout`).
- [x] Manifest con permisos `INTERNET` y `CAMERA` únicamente.
- [x] `android:allowBackup="false"`.
- [x] `MainActivity` es la única Activity con `exported="true"`.
- [x] 15 Activities internas mantienen `exported="false"`.
- [x] Cámara declarada como no obligatoria (`android:required="false"`).
- [x] Los cuatro helpers Firestore están presentes.
- [x] No se detectó `collection(...).add(...)` para generar IDs Firestore de las entidades sincronizadas.
- [x] Se mantienen los IDs SQLite como IDs de documentos Firestore.
- [x] Se mantiene la validación de coherencia Firebase UID / usuario SQLite incorporada en el Avance 38.
- [x] Se mantiene la protección de ciclo de vida en `ControlesActivity` con `isFinishing()` / `isDestroyed()`.
- [x] Se detectaron cinco usos de `ExecutorService` y cinco llamadas `shutdown()`.
- [x] No se detectaron llamadas Java a `Log.d`, `Log.i`, `Log.e`, `System.out.println` ni `printStackTrace`.
- [x] `PasswordUtils`, `SessionManager`, `ContentValues` y consultas parametrizadas se mantienen dentro de la arquitectura existente.
- [x] Las fotografías continúan locales mediante `foto_path`.
- [x] No existe `EditarDesparasitacionActivity`.
- [x] Las reglas Firestore definitivas fueron preparadas en `docs/firebase/firestore_rules_final.txt`.
- [x] Se conserva `docs/AUDITORIA_AVANCE38.md`.
- [x] Se conservan las reglas históricas de los Avances 33 al 37.
- [x] Se conservan los dos diagramas del proyecto.
- [x] README final actualizado para el Avance 39.
- [x] Configuración Firebase final documentada.
- [x] Validación final documentada.

## Requiere prueba manual

- [ ] Abrir `PetHealth_Avance39` en Android Studio.
- [ ] Ejecutar Gradle Sync con acceso a Internet.
- [ ] Obtener `BUILD SUCCESSFUL` mediante `assembleDebug` o Build de Android Studio.
- [ ] Confirmar en Firebase Console que Email/Password está habilitado.
- [ ] Confirmar que Cloud Firestore está creado en `pethealth-c81a9`.
- [ ] Publicar manualmente `docs/firebase/firestore_rules_final.txt`.
- [ ] Registrar un usuario real.
- [ ] Probar login real.
- [ ] Probar logout real.
- [ ] Probar cambio Usuario A → Usuario B y aislamiento de datos.
- [ ] Registrar, listar, editar y eliminar una mascota.
- [ ] Tomar y conservar una fotografía local de mascota.
- [ ] Probar registrar, listar, editar y eliminar vacunas.
- [ ] Probar cambio de mascota durante edición de vacuna.
- [ ] Probar registrar, listar, editar y eliminar controles.
- [ ] Probar próximos controles.
- [ ] Probar cambio de mascota durante edición de control.
- [ ] Probar registrar, listar y eliminar desparasitaciones.
- [ ] Verificar visualmente documentos en Firestore.
- [ ] Probar eliminación de una mascota con sus subcolecciones remotas.
- [ ] Probar funcionamiento local sin conexión y resincronización posterior.
- [ ] Probar cámara en un dispositivo/emulador compatible.

## Resultado del intento de compilación en este entorno

Se ejecutó:

```text
./gradlew assembleDebug
```

El wrapper intentó descargar Gradle 8.9 desde `services.gradle.org`, pero el entorno devolvió `java.net.UnknownHostException: services.gradle.org`.

El proceso terminó antes de evaluar o compilar el proyecto. Por esta razón, **no se marca BUILD SUCCESSFUL** y la compilación real queda como prueba manual pendiente.
