package com.example.pethealth.control;

import com.example.pethealth.auth.SessionManager;
import com.example.pethealth.database.DatabaseHelper;
import com.example.pethealth.model.Control;
import com.example.pethealth.model.Mascota;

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
 * Sincroniza los controles médicos locales con Cloud Firestore.
 * SQLite continúa siendo la fuente principal para el CRUD y la interfaz.
 */
public final class ControlFirestoreHelper {

    private static final String COLECCION_USUARIOS = "usuarios";
    private static final String SUBCOLECCION_MASCOTAS = "mascotas";
    private static final String SUBCOLECCION_CONTROLES = "controles";

    private ControlFirestoreHelper() {
    }

    /** Crea o actualiza un control usando el ID SQLite como ID del documento. */
    public static Task<Void> sincronizarControl(
            Context context,
            DatabaseHelper databaseHelper,
            Control control
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || !controlValidoDelUsuario(databaseHelper, control)) {
            return null;
        }

        return referenciaControl(
                sesion.firebaseUid,
                control.getMascotaId(),
                control.getId()
        ).set(crearDatosControl(control));
    }

    /** Sincroniza progresivamente los controles locales de la sesión actual. */
    public static void sincronizarControlesLocales(
            Context context,
            DatabaseHelper databaseHelper,
            List<Control> controles
    ) {
        if (controles == null || controles.isEmpty()) {
            return;
        }

        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null) {
            return;
        }

        for (Control control : controles) {
            if (controlValidoDelUsuario(databaseHelper, control)) {
                referenciaControl(
                        sesion.firebaseUid,
                        control.getMascotaId(),
                        control.getId()
                ).set(crearDatosControl(control));
            }
        }
    }

    /**
     * Mueve un control entre mascotas cuando la edición cambia la mascota asociada.
     * El batch conserva el mismo control_id y evita duplicados remotos.
     */
    public static Task<Void> moverControl(
            Context context,
            DatabaseHelper databaseHelper,
            long mascotaIdAnterior,
            Control controlActualizado
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        if (sesion == null || mascotaIdAnterior <= 0
                || !controlValidoDelUsuario(databaseHelper, controlActualizado)) {
            return null;
        }

        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        DocumentReference referenciaAnterior = referenciaControl(
                sesion.firebaseUid,
                mascotaIdAnterior,
                controlActualizado.getId()
        );
        DocumentReference referenciaNueva = referenciaControl(
                sesion.firebaseUid,
                controlActualizado.getMascotaId(),
                controlActualizado.getId()
        );

        WriteBatch batch = firestore.batch();
        batch.delete(referenciaAnterior);
        batch.set(referenciaNueva, crearDatosControl(controlActualizado));
        return batch.commit();
    }

    /** Elimina el documento remoto de un control ya eliminado correctamente de SQLite. */
    public static Task<Void> eliminarControl(
            Context context,
            DatabaseHelper databaseHelper,
            long mascotaId,
            long controlId
    ) {
        SesionFirebase sesion = obtenerSesionValida(context, databaseHelper);
        Mascota mascota = databaseHelper == null ? null : databaseHelper.obtenerMascotaPorId(mascotaId);
        if (sesion == null || mascota == null || controlId <= 0) {
            return null;
        }

        return referenciaControl(sesion.firebaseUid, mascotaId, controlId).delete();
    }

    private static boolean controlValidoDelUsuario(DatabaseHelper databaseHelper, Control control) {
        if (databaseHelper == null || control == null || control.getId() <= 0 || control.getMascotaId() <= 0) {
            return false;
        }

        Control controlLocal = databaseHelper.obtenerControlPorId(control.getId());
        if (controlLocal == null || controlLocal.getMascotaId() != control.getMascotaId()) {
            return false;
        }

        return databaseHelper.obtenerMascotaPorId(control.getMascotaId()) != null;
    }

    private static Map<String, Object> crearDatosControl(Control control) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("id", control.getId());
        datos.put("mascota_id", control.getMascotaId());
        datos.put("tipo", control.getTipo());
        datos.put("fecha", control.getFecha());
        datos.put("estado", control.getEstado());
        datos.put("observacion", control.getObservacion());
        datos.put("ultima_actualizacion", FieldValue.serverTimestamp());
        return datos;
    }

    private static DocumentReference referenciaControl(
            String firebaseUid,
            long mascotaId,
            long controlId
    ) {
        return FirebaseFirestore.getInstance()
                .collection(COLECCION_USUARIOS)
                .document(firebaseUid)
                .collection(SUBCOLECCION_MASCOTAS)
                .document(String.valueOf(mascotaId))
                .collection(SUBCOLECCION_CONTROLES)
                .document(String.valueOf(controlId));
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
