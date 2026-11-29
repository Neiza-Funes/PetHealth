package com.example.pethealth.vacuna;

import com.example.pethealth.auth.SessionManager;
import com.example.pethealth.database.DatabaseHelper;
import com.example.pethealth.model.Mascota;
import com.example.pethealth.model.Vacuna;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import android.content.Context;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sincroniza las vacunas locales con Cloud Firestore.
 * SQLite continúa siendo la fuente principal para el CRUD y la interfaz.
 */
public final class VacunaFirestoreHelper {

    private static final String COLECCION_USUARIOS = "usuarios";
    private static final String SUBCOLECCION_MASCOTAS = "mascotas";
    private static final String SUBCOLECCION_VACUNAS = "vacunas";

    private VacunaFirestoreHelper() {
    }

    /** Crea o actualiza una vacuna usando el ID SQLite como ID del documento. */
    public static Task<Void> sincronizarVacuna(
            Context context,
            DatabaseHelper databaseHelper,
            Vacuna vacuna
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || !vacunaValidaDelUsuario(databaseHelper, vacuna)) {
            return null;
        }

        return referenciaVacuna(
                sesion.firebaseUid,
                vacuna.getMascotaId(),
                vacuna.getId()
        ).set(crearDatosVacuna(vacuna));
    }

    /** Sincroniza progresivamente las vacunas locales visibles para la sesión actual. */
    public static void sincronizarVacunasLocales(
            Context context,
            DatabaseHelper databaseHelper,
            List<Vacuna> vacunas
    ) {
        if (vacunas == null || vacunas.isEmpty()) {
            return;
        }

        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null) {
            return;
        }

        for (Vacuna vacuna : vacunas) {
            if (vacunaValidaDelUsuario(databaseHelper, vacuna)) {
                referenciaVacuna(
                        sesion.firebaseUid,
                        vacuna.getMascotaId(),
                        vacuna.getId()
                ).set(crearDatosVacuna(vacuna));
            }
        }
    }

    /**
     * Mueve una vacuna entre mascotas cuando la edición cambia la mascota asociada.
     * El batch evita crear un segundo documento con otro ID.
     */
    public static Task<Void> moverVacuna(
            Context context,
            DatabaseHelper databaseHelper,
            long mascotaIdAnterior,
            Vacuna vacunaActualizada
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || mascotaIdAnterior <= 0
                || !vacunaValidaDelUsuario(databaseHelper, vacunaActualizada)) {
            return null;
        }

        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        DocumentReference referenciaAnterior = referenciaVacuna(
                sesion.firebaseUid,
                mascotaIdAnterior,
                vacunaActualizada.getId()
        );
        DocumentReference referenciaNueva = referenciaVacuna(
                sesion.firebaseUid,
                vacunaActualizada.getMascotaId(),
                vacunaActualizada.getId()
        );

        WriteBatch batch = firestore.batch();
        batch.delete(referenciaAnterior);
        batch.set(referenciaNueva, crearDatosVacuna(vacunaActualizada));
        return batch.commit();
    }

    /** Elimina el documento remoto de una vacuna ya eliminada correctamente de SQLite. */
    public static Task<Void> eliminarVacuna(
            Context context,
            DatabaseHelper databaseHelper,
            long mascotaId,
            long vacunaId
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        Mascota mascota = databaseHelper == null ? null : databaseHelper.obtenerMascotaPorId(mascotaId);
        if (sesion == null || mascota == null || vacunaId <= 0) {
            return null;
        }

        return referenciaVacuna(sesion.firebaseUid, mascotaId, vacunaId).delete();
    }

    private static boolean vacunaValidaDelUsuario(DatabaseHelper databaseHelper, Vacuna vacuna) {
        if (databaseHelper == null || vacuna == null || vacuna.getId() <= 0 || vacuna.getMascotaId() <= 0) {
            return false;
        }

        Vacuna vacunaLocal = databaseHelper.obtenerVacunaPorId(vacuna.getId());
        if (vacunaLocal == null || vacunaLocal.getMascotaId() != vacuna.getMascotaId()) {
            return false;
        }

        return databaseHelper.obtenerMascotaPorId(vacuna.getMascotaId()) != null;
    }

    private static Map<String, Object> crearDatosVacuna(Vacuna vacuna) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("id", vacuna.getId());
        datos.put("mascota_id", vacuna.getMascotaId());
        datos.put("nombre", vacuna.getNombre());
        datos.put("fecha", vacuna.getFecha());
        datos.put("estado", vacuna.getEstado());
        datos.put("ultima_actualizacion", FieldValue.serverTimestamp());
        return datos;
    }

    private static DocumentReference referenciaVacuna(
            String firebaseUid,
            long mascotaId,
            long vacunaId
    ) {
        return FirebaseFirestore.getInstance()
                .collection(COLECCION_USUARIOS)
                .document(firebaseUid)
                .collection(SUBCOLECCION_MASCOTAS)
                .document(String.valueOf(mascotaId))
                .collection(SUBCOLECCION_VACUNAS)
                .document(String.valueOf(vacunaId));
    }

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
