package com.example.tugaspmob

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tugaspmob.databinding.ActivitySignUpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        binding.textView.setOnClickListener { finish() }

        binding.button.setOnClickListener {
            val email = binding.emailEt.text.toString().trim()
            val domain = "@webmail.uad.ac.id"
            val pass = binding.passET.text.toString()
            val confirmPass = binding.confirmPassEt.text.toString()
            val name = binding.usernameEt.text.toString()

            if (email.isNotEmpty() && pass.isNotEmpty() && name.isNotEmpty()) {
                if (email.endsWith(domain)) {
                    if (pass == confirmPass) {
                        firebaseAuth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val uid = task.result?.user?.uid
                                if (uid != null) {
                                    val userMap = hashMapOf(
                                        "uid" to uid,
                                        "username" to name,
                                        "email" to email,
                                        "role" to "user"
                                    )
                                    firestore.collection("users").document(uid).set(userMap)
                                        .addOnSuccessListener {
                                            Toast.makeText(this, "Registrasi Berhasil!", Toast.LENGTH_SHORT).show()
                                            startActivity(Intent(this, SignInActivity::class.java))
                                            finish()
                                        }
                                }
                            } else {
                                Toast.makeText(this, task.exception.toString(), Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(this, "Password tidak sama", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "Hanya akun @webmail.uad.ac.id yang diizinkan!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Isi semua data", Toast.LENGTH_SHORT).show()
            }
        }
    }
}