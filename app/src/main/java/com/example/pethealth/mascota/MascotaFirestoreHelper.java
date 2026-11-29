package com.example.pethealth.mascota;

import com.example.pethealth.auth.SessionManager;
import com.example.pethealth.database.DatabaseHelper;
import com.example.pethealth.model.Mascota;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sincroniza únicamente los datos básicos de mascotas con Cloud Firestore.
 * SQLite continúa siendo la fuente local principal y las fotografías no se suben.
 */
public final class MascotaFirestoreHelper {

    private static final String COLECCION_USUARIOS = "usuarios";
    private static final String SUBCOLECCION_MASCOTAS = "mascotas";

    private MascotaFirestoreHelper() {
    }

    /**
     * Crea o actualiza el documento Firestore que representa una mascota local.
     * Usa el ID SQLite como ID del documento para evitar duplicados.
     */
    public static Task<Void> sincronizarMascota(
            Context context,
            DatabaseHelper databaseHelper,
            Mascota mascota
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || mascota == null || mascota.getId() <= 0
                || mascota.getUsuarioId() != sesion.usuarioId) {
            return null;
        }

        Map<String, Object> datos = new HashMap<>();
        datos.put("id", mascota.getId());
        datos.put("usuario_id", mascota.getUsuarioId());
        datos.put("nombre", mascota.getNombre());
        datos.put("especie", mascota.getEspecie());
        datos.put("edad", mascota.getEdad());
        datos.put("raza", mascota.getRaza());

        return referenciaMascota(sesion.firebaseUid, mascota.getId()).set(datos);
    }

    /**
     * Sincroniza progresivamente las mascotas locales del usuario autenticado.
     */
    public static void sincronizarMascotasLocales(
            Context context,
            DatabaseHelper databaseHelper,
            List<Mascota> mascotas
    ) {
        if (mascotas == null || mascotas.isEmpty()) {
            return;
        }

        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null) {
            return;
        }

        for (Mascota mascota : mascotas) {
            if (mascota != null && mascota.getId() > 0
                    && mascota.getUsuarioId() == sesion.usuarioId) {
                Map<String, Object> datos = new HashMap<>();
                datos.put("id", mascota.getId());
                datos.put("usuario_id", mascota.getUsuarioId());
                datos.put("nombre", mascota.getNombre());
                datos.put("especie", mascota.getEspecie());
                datos.put("edad", mascota.getEdad());
                datos.put("raza", mascota.getRaza());

                referenciaMascota(sesion.firebaseUid, mascota.getId()).set(datos);
            }
        }
    }

    /**
     * Elimina vacunas, controles y desparasitaciones remotas antes de borrar el documento de la mascota.
     * Firestore no elimina subcolecciones automáticamente al borrar el documento padre.
     */
    public static Task<Void> eliminarMascota(
            Context context,
            DatabaseHelper databaseHelper,
            long mascotaId
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || mascotaId <= 0) {
            return null;
        }

        DocumentReference mascotaRef = referenciaMascota(sesion.firebaseUid, mascotaId);
        return mascotaRef.collection("vacunas").get()
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            throw exception;
                        }
                        throw new IllegalStateException("No fue posible consultar las vacunas remotas.");
                    }

                    QuerySnapshot snapshot = task.getResult();
                    List<Task<?>> eliminaciones = new ArrayList<>();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot documento : snapshot) {
                            eliminaciones.add(documento.getReference().delete());
                        }
                    }
                    return Tasks.whenAll(eliminaciones);
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            throw exception;
                        }
                        throw new IllegalStateException("No fue posible eliminar las vacunas remotas.");
                    }
                    return mascotaRef.collection("controles").get();
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            throw exception;
                        }
                        throw new IllegalStateException("No fue posible consultar los controles remotos.");
                    }

                    QuerySnapshot snapshot = task.getResult();
                    List<Task<?>> eliminaciones = new ArrayList<>();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot documento : snapshot) {
                            eliminaciones.add(documento.getReference().delete());
                        }
                    }
                    return Tasks.whenAll(eliminaciones);
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            throw exception;
                        }
                        throw new IllegalStateException("No fue posible eliminar los controles remotos.");
                    }
                    return mascotaRef.collection("desparasitaciones").get();
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            throw exception;
                        }
                        throw new IllegalStateException("No fue posible consultar las desparasitaciones remotas.");
                    }

                    QuerySnapshot snapshot = task.getResult();
                    List<Task<?>> eliminaciones = new ArrayList<>();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot documento : snapshot) {
                            eliminaciones.add(documento.getReference().delete());
                        }
                    }
                    return Tasks.whenAll(eliminaciones);
                })
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        if (exception != null) {
                            throw exception;
                        }
                        throw new IllegalStateException("No fue posible eliminar las desparasitaciones remotas.");
                    }
                    return mascotaRef.delete();
                });
    }

    private static DocumentReference referenciaMascota(String firebaseUid, long mascotaId) {
        return FirebaseFirestore.getInstance()
                .collection(COLECCION_USUARIOS)
                .document(firebaseUid)
                .collection(SUBCOLECCION_MASCOTAS)
                .document(String.valueOf(mascotaId));
    }

    /**
     * Comprueba que la sesión Firebase corresponde al mismo usuario guardado en SQLite.
     */
    private static SesionFirebase obtenerSesionValida(
            Context context,
            DatabaseHelper databaseHelper
    ) {
        if (context == null || databaseHelper == null) {
            return null;
        }

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null || firebaseUser.getUid() == null
                || firebaseUser.getUid().trim().isEmpty()) {
            return null;
        }

        long usuarioId = new SessionManager(context).obtenerUsuarioId();
        if (usuarioId <= 0) {
            return null;
        }

        String firebaseUidLocal = databaseHelper.obtenerFirebaseUidUsuario(usuarioId);
        String firebaseUidActual = firebaseUser.getUid().trim();
        if (firebaseUidLocal == null || !firebaseUidActual.equals(firebaseUidLocal.trim())) {
            return null;
        }

        return new SesionFirebase(usuarioId, firebaseUidActual);
    }

    private static final class SesionFirebase {
        private final long usuarioId;
        private final String firebaseUid;

        private SesionFirebase(long usuarioId, String firebaseUid) {
            this.usuarioId = usuarioId;
            this.firebaseUid = firebaseUid;
        }
    }
}
