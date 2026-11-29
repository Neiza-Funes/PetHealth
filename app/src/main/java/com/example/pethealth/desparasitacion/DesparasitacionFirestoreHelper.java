package com.example.pethealth.desparasitacion;

import com.example.pethealth.auth.SessionManager;
import com.example.pethealth.database.DatabaseHelper;
import com.example.pethealth.model.Desparasitacion;
import com.example.pethealth.model.Mascota;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import android.content.Context;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sincroniza los registros locales de desparasitación con Cloud Firestore.
 * SQLite continúa siendo la fuente principal para el registro, listado y eliminación.
 */
public final class DesparasitacionFirestoreHelper {

    private static final String COLECCION_USUARIOS = "usuarios";
    private static final String SUBCOLECCION_MASCOTAS = "mascotas";
    private static final String SUBCOLECCION_DESPARASITACIONES = "desparasitaciones";

    private DesparasitacionFirestoreHelper() {
    }

    /** Crea o actualiza una desparasitación usando el ID SQLite como ID del documento. */
    public static Task<Void> sincronizarDesparasitacion(
            Context context,
            DatabaseHelper databaseHelper,
            Desparasitacion desparasitacion
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || !desparasitacionValidaDelUsuario(databaseHelper, desparasitacion)) {
            return null;
        }

        return referenciaDesparasitacion(
                sesion.firebaseUid,
                desparasitacion.getMascotaId(),
                desparasitacion.getId()
        ).set(crearDatosDesparasitacion(desparasitacion));
    }

    /** Sincroniza progresivamente los registros locales visibles para la sesión actual. */
    public static void sincronizarDesparasitacionesLocales(
            Context context,
            DatabaseHelper databaseHelper,
            List<Desparasitacion> desparasitaciones
    ) {
        if (desparasitaciones == null || desparasitaciones.isEmpty()) {
            return;
        }

        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null) {
            return;
        }

        for (Desparasitacion desparasitacion : desparasitaciones) {
            if (desparasitacionValidaDelUsuario(databaseHelper, desparasitacion)) {
                referenciaDesparasitacion(
                        sesion.firebaseUid,
                        desparasitacion.getMascotaId(),
                        desparasitacion.getId()
                ).set(crearDatosDesparasitacion(desparasitacion));
            }
        }
    }

    /** Elimina el documento remoto de un registro ya eliminado correctamente de SQLite. */
    public static Task<Void> eliminarDesparasitacion(
            Context context,
            DatabaseHelper databaseHelper,
            long mascotaId,
            long desparasitacionId
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        Mascota mascota = databaseHelper == null ? null : databaseHelper.obtenerMascotaPorId(mascotaId);
        if (sesion == null || mascota == null || desparasitacionId <= 0) {
            return null;
        }

        return referenciaDesparasitacion(
                sesion.firebaseUid, mascotaId, desparasitacionId
        ).delete();
    }

    private static boolean desparasitacionValidaDelUsuario(
            DatabaseHelper databaseHelper,
            Desparasitacion desparasitacion
    ) {
        if (databaseHelper == null || desparasitacion == null
                || desparasitacion.getId() <= 0 || desparasitacion.getMascotaId() <= 0) {
            return false;
        }

        // obtenerMascotaPorId() ya limita la mascota al usuario de la sesión local activa.
        return databaseHelper.obtenerMascotaPorId(desparasitacion.getMascotaId()) != null;
    }

    private static Map<String, Object> crearDatosDesparasitacion(Desparasitacion desparasitacion) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("id", desparasitacion.getId());
        datos.put("mascota_id", desparasitacion.getMascotaId());
        datos.put("producto", desparasitacion.getProducto());
        datos.put("fecha", desparasitacion.getFecha());
        datos.put("proxima_fecha", desparasitacion.getProximaFecha());
        datos.put("observacion", desparasitacion.getObservacion());
        datos.put("ultima_actualizacion", FieldValue.serverTimestamp());
        return datos;
    }

    private static DocumentReference referenciaDesparasitacion(
            String firebaseUid,
            long mascotaId,
            long desparasitacionId
    ) {
        return FirebaseFirestore.getInstance()
                .collection(COLECCION_USUARIOS)
                .document(firebaseUid)
                .collection(SUBCOLECCION_MASCOTAS)
                .document(String.valueOf(mascotaId))
                .collection(SUBCOLECCION_DESPARASITACIONES)
                .document(String.valueOf(desparasitacionId));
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
