package com.example.pethealth.auth;

import com.example.pethealth.InicioActivity;
import com.example.pethealth.R;
import com.example.pethealth.database.DatabaseHelper;
import com.example.pethealth.model.Usuario;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends Activity {

    private EditText edtCorreo;
    private EditText edtPassword;
    private TextView txtMostrarPassword;
    private boolean passwordVisible = false;
    private SessionManager sessionManager;
    private DatabaseHelper databaseHelper;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;
    private Button btnIniciarSesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );

        sessionManager = new SessionManager(this);
        databaseHelper = new DatabaseHelper(this);
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        sessionManager.migrarSesionAntiguaSiEsNecesario(databaseHelper);

        if (sessionManager.haySesionActiva() && sessionManager.obtenerUsuarioId() > 0) {
            if (sesionFirebaseCoincide()) {
                abrirInicioYLimpiaPila();
                return;
            }

            sessionManager.cerrarSesion();
            firebaseAuth.signOut();
        }

        setContentView(R.layout.activity_login);

        edtCorreo = findViewById(R.id.edtCorreo);
        edtPassword = findViewById(R.id.edtPassword);
        txtMostrarPassword = findViewById(R.id.txtMostrarPassword);
        TextView txtOlvidePassword = findViewById(R.id.txtOlvidePassword);
        TextView txtIrRegistro = findViewById(R.id.txtIrRegistro);
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion);

        txtMostrarPassword.setOnClickListener(v -> cambiarVisibilidadPassword());

        txtOlvidePassword.setOnClickListener(v ->
                Toast.makeText(LoginActivity.this,
                        R.string.toast_recuperar,
                        Toast.LENGTH_SHORT).show());

        txtIrRegistro.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegistroActivity.class);
            startActivity(intent);
        });

        btnIniciarSesion.setOnClickListener(v -> validarLogin());
    }

    private boolean sesionFirebaseCoincide() {
        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
        if (firebaseUser == null || firebaseUser.getUid() == null
                || firebaseUser.getUid().trim().isEmpty()) {
            return false;
        }

        String firebaseUidLocal = databaseHelper.obtenerFirebaseUidUsuario(
                sessionManager.obtenerUsuarioId()
        );
        return firebaseUidLocal != null
                && firebaseUser.getUid().trim().equals(firebaseUidLocal.trim());
    }

    private void cambiarVisibilidadPassword() {
        passwordVisible = !passwordVisible;

        if (passwordVisible) {
            edtPassword.setTransformationMethod(null);
            txtMostrarPassword.setText(R.string.ocultar_password);
        } else {
            edtPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            txtMostrarPassword.setText(R.string.mostrar_password);
        }

        edtPassword.setSelection(edtPassword.getText().length());
    }

    private void validarLogin() {
        String correo = edtCorreo.getText().toString().trim();
        String password = edtPassword.getText().toString();

        edtCorreo.setError(null);
        edtPassword.setError(null);

        if (correo.isEmpty()) {
            edtCorreo.setError(getString(R.string.error_login_correo_vacio));
            edtCorreo.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            edtCorreo.setError(getString(R.string.error_login_correo_invalido));
            edtCorreo.requestFocus();
            return;
        }

        if (password.trim().isEmpty()) {
            edtPassword.setError(getString(R.string.error_login_password_vacio));
            edtPassword.requestFocus();
            return;
        }

        String passwordHash = PasswordUtils.hashPassword(password);
        Usuario usuario = databaseHelper.validarUsuario(correo, passwordHash);

        if (usuario == null) {
            Toast.makeText(this, R.string.error_credenciales_incorrectas, Toast.LENGTH_SHORT).show();
            edtPassword.setText("");
            edtPassword.requestFocus();
            return;
        }

        iniciarSesionFirebase(usuario, correo, password);
    }

    private void iniciarSesionFirebase(Usuario usuario, String correo, String password) {
        btnIniciarSesion.setEnabled(false);

        firebaseAuth.signOut();

        firebaseAuth.signInWithEmailAndPassword(correo, password)
                .addOnCompleteListener(this, task -> {
                    btnIniciarSesion.setEnabled(true);

                    if (!task.isSuccessful()) {
                        mostrarErrorFirebaseLogin(task.getException());
                        edtPassword.setText("");
                        edtPassword.requestFocus();
                        return;
                    }

                    FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                    if (firebaseUser == null || firebaseUser.getUid() == null
                            || firebaseUser.getUid().trim().isEmpty()) {
                        firebaseAuth.signOut();
                        Toast.makeText(this,
                                R.string.toast_error_firebase_login,
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String firebaseUid = firebaseUser.getUid().trim();
                    String firebaseUidLocal = databaseHelper.obtenerFirebaseUidUsuario(usuario.getId());

                    if (firebaseUidLocal == null) {
                        if (databaseHelper.existeFirebaseUidEnOtroUsuario(firebaseUid, usuario.getId())
                                || !databaseHelper.actualizarFirebaseUidUsuario(usuario.getId(), firebaseUid)) {
                            firebaseAuth.signOut();
                            Toast.makeText(this,
                                    R.string.error_firebase_uid_inconsistente,
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                    } else if (!firebaseUidLocal.equals(firebaseUid)) {
                        firebaseAuth.signOut();
                        Toast.makeText(this,
                                R.string.error_firebase_uid_inconsistente,
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    sincronizarPerfilFirestore(usuario, firebaseUid);
                });
    }

    private void sincronizarPerfilFirestore(Usuario usuario, String firebaseUid) {
        DocumentReference perfilRef = firestore.collection("usuarios").document(firebaseUid);

        perfilRef.get().addOnCompleteListener(this, task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                finalizarLogin(usuario, true);
                return;
            }

            if (task.getResult().exists()) {
                Map<String, Object> actualizacion = new HashMap<>();
                actualizacion.put("uid", firebaseUid);
                actualizacion.put("nombre", usuario.getNombre());
                actualizacion.put("correo", usuario.getCorreo());
                actualizacion.put("ultima_actualizacion", FieldValue.serverTimestamp());

                perfilRef.update(actualizacion)
                        .addOnCompleteListener(updateTask ->
                                finalizarLogin(usuario, !updateTask.isSuccessful()));
                return;
            }

            Map<String, Object> perfil = new HashMap<>();
            perfil.put("uid", firebaseUid);
            perfil.put("nombre", usuario.getNombre());
            perfil.put("correo", usuario.getCorreo());
            perfil.put("fecha_creacion", FieldValue.serverTimestamp());
            perfil.put("ultima_actualizacion", FieldValue.serverTimestamp());

            perfilRef.set(perfil)
                    .addOnCompleteListener(setTask ->
                            finalizarLogin(usuario, !setTask.isSuccessful()));
        });
    }

    private void finalizarLogin(Usuario usuario, boolean firestorePendiente) {
        sessionManager.iniciarSesion(usuario);

        if (firestorePendiente) {
            Toast.makeText(this,
                    R.string.toast_firestore_perfil_pendiente,
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.toast_login_ok, Toast.LENGTH_SHORT).show();
        }

        abrirInicioYLimpiaPila();
    }

    private void mostrarErrorFirebaseLogin(Exception exception) {
        int mensaje = R.string.toast_error_firebase_login;

        if (exception instanceof FirebaseNetworkException) {
            mensaje = R.string.error_firebase_login_sin_conexion;
        } else if (exception instanceof FirebaseAuthInvalidUserException) {
            String codigo = ((FirebaseAuthInvalidUserException) exception).getErrorCode();

            if ("ERROR_USER_DISABLED".equals(codigo)) {
                mensaje = R.string.error_firebase_login_usuario_deshabilitado;
            } else {
                mensaje = R.string.error_firebase_login_cuenta_no_disponible;
            }
        } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            String codigo = ((FirebaseAuthInvalidCredentialsException) exception).getErrorCode();

            if ("ERROR_INVALID_EMAIL".equals(codigo)) {
                mensaje = R.string.error_correo_firebase_invalido;
            } else {
                mensaje = R.string.error_firebase_login_credenciales;
            }
        }

        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    private void abrirInicioYLimpiaPila() {
        Intent intent = new Intent(LoginActivity.this, InicioActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
