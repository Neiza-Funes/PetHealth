package com.example.pethealth.auth;

import com.example.pethealth.R;
import com.example.pethealth.database.DatabaseHelper;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import android.app.Activity;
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

public class RegistroActivity extends Activity {

    private EditText edtNombre;
    private EditText edtCorreo;
    private EditText edtPassword;
    private EditText edtConfirmarPassword;
    private TextView txtMostrarPassword;
    private boolean passwordVisible = false;
    private DatabaseHelper databaseHelper;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;
    private Button btnCrearCuenta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );
        setContentView(R.layout.activity_registro);

        databaseHelper = new DatabaseHelper(this);
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        edtNombre = findViewById(R.id.edtNombre);
        edtCorreo = findViewById(R.id.edtCorreoRegistro);
        edtPassword = findViewById(R.id.edtPasswordRegistro);
        edtConfirmarPassword = findViewById(R.id.edtConfirmarPassword);
        txtMostrarPassword = findViewById(R.id.txtMostrarPasswordRegistro);
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta);
        TextView txtIrLogin = findViewById(R.id.txtIrLogin);

        txtMostrarPassword.setOnClickListener(v -> cambiarVisibilidadPassword());
        btnCrearCuenta.setOnClickListener(v -> registrarUsuario());
        txtIrLogin.setOnClickListener(v -> finish());
    }

    private void cambiarVisibilidadPassword() {
        passwordVisible = !passwordVisible;

        if (passwordVisible) {
            edtPassword.setTransformationMethod(null);
            edtConfirmarPassword.setTransformationMethod(null);
            txtMostrarPassword.setText(R.string.ocultar_password);
        } else {
            edtPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            edtConfirmarPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            txtMostrarPassword.setText(R.string.mostrar_password);
        }

        edtPassword.setSelection(edtPassword.getText().length());
        edtConfirmarPassword.setSelection(edtConfirmarPassword.getText().length());
    }

    private void registrarUsuario() {
        String nombre = edtNombre.getText().toString().trim();
        String correo = edtCorreo.getText().toString().trim();
        String password = edtPassword.getText().toString();
        String confirmarPassword = edtConfirmarPassword.getText().toString();

        if (nombre.isEmpty()) {
            edtNombre.setError(getString(R.string.error_nombre_vacio));
            edtNombre.requestFocus();
            return;
        }

        if (correo.isEmpty()) {
            edtCorreo.setError(getString(R.string.error_correo_vacio));
            edtCorreo.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            edtCorreo.setError(getString(R.string.error_correo_invalido));
            edtCorreo.requestFocus();
            return;
        }

        if (password.trim().isEmpty()) {
            edtPassword.setError(getString(R.string.error_password_vacio));
            edtPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            edtPassword.setError(getString(R.string.error_password_corta));
            edtPassword.requestFocus();
            return;
        }

        if (confirmarPassword.trim().isEmpty()) {
            edtConfirmarPassword.setError(getString(R.string.error_confirmar_password));
            edtConfirmarPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmarPassword)) {
            edtConfirmarPassword.setError(getString(R.string.error_password_no_coincide));
            edtConfirmarPassword.requestFocus();
            return;
        }

        if (databaseHelper.existeUsuarioPorCorreo(correo)) {
            edtCorreo.setError(getString(R.string.error_correo_ya_registrado));
            edtCorreo.requestFocus();
            return;
        }

        btnCrearCuenta.setEnabled(false);

        firebaseAuth.createUserWithEmailAndPassword(correo, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        btnCrearCuenta.setEnabled(true);
                        mostrarErrorFirebase(task.getException());
                        return;
                    }

                    FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                    if (firebaseUser == null || firebaseUser.getUid() == null
                            || firebaseUser.getUid().trim().isEmpty()) {
                        eliminarCuentaFirebaseTrasErrorLocal(firebaseUser);
                        return;
                    }

                    String firebaseUid = firebaseUser.getUid().trim();
                    String passwordHash = PasswordUtils.hashPassword(password);
                    long usuarioId = databaseHelper.insertarUsuario(
                            nombre,
                            correo,
                            passwordHash,
                            firebaseUid
                    );

                    if (usuarioId == -1) {
                        eliminarCuentaFirebaseTrasErrorLocal(firebaseUser);
                        return;
                    }

                    crearPerfilFirestore(firebaseUid, nombre, correo);
                });
    }

    private void crearPerfilFirestore(String firebaseUid, String nombre, String correo) {
        Map<String, Object> perfil = new HashMap<>();
        perfil.put("uid", firebaseUid);
        perfil.put("nombre", nombre);
        perfil.put("correo", correo);
        perfil.put("fecha_creacion", FieldValue.serverTimestamp());
        perfil.put("ultima_actualizacion", FieldValue.serverTimestamp());

        firestore.collection("usuarios")
                .document(firebaseUid)
                .set(perfil)
                .addOnCompleteListener(task -> {
                    firebaseAuth.signOut();

                    if (task.isSuccessful()) {
                        Toast.makeText(this, R.string.toast_registro_ok, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this,
                                R.string.toast_firestore_perfil_pendiente,
                                Toast.LENGTH_LONG).show();
                    }

                    finish();
                });
    }

    private void mostrarErrorFirebase(Exception exception) {
        int mensaje = R.string.toast_error_firebase_registro;

        if (exception instanceof FirebaseAuthUserCollisionException) {
            mensaje = R.string.error_correo_firebase_registrado;
        } else if (exception instanceof FirebaseAuthWeakPasswordException) {
            mensaje = R.string.error_password_firebase_debil;
        } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            mensaje = R.string.error_correo_firebase_invalido;
        } else if (exception instanceof FirebaseNetworkException) {
            mensaje = R.string.error_firebase_sin_conexion;
        }

        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    private void eliminarCuentaFirebaseTrasErrorLocal(FirebaseUser firebaseUser) {
        if (firebaseUser == null) {
            firebaseAuth.signOut();
            btnCrearCuenta.setEnabled(true);
            Toast.makeText(this, R.string.toast_error_registro_usuario, Toast.LENGTH_SHORT).show();
            return;
        }

        firebaseUser.delete().addOnCompleteListener(deleteTask -> {
            firebaseAuth.signOut();
            btnCrearCuenta.setEnabled(true);
            Toast.makeText(this, R.string.toast_error_registro_usuario, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) {
            databaseHelper.close();
        }
        super.onDestroy();
    }
}
