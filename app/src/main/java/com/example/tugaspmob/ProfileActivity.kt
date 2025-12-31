package com.example.tugaspmob

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.util.Base64
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import android.view.View


class ProfileActivity : AppCompatActivity() {

    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var imgProfile: ImageView

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.profile)

        tvName = findViewById(R.id.txtName)
        tvEmail = findViewById(R.id.txtEmail)
        imgProfile = findViewById(R.id.imgProfile)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()


        imgProfile.clipToOutline = true

        imgProfile.setOnClickListener {
            showImageSourceDialog()
        }

        loadUserProfile()

        findViewById<CardView>(R.id.btnEditName).setOnClickListener {
            showEditNameDialog()
        }

        findViewById<CardView>(R.id.btnChangePass).setOnClickListener {
            showReauthenticateDialog()
        }

        findViewById<CardView>(R.id.btnLogoutCard).setOnClickListener {
            auth.signOut()
            startActivity(
                Intent(this, SignInActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )
            finish()
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.selectedItemId = R.id.profile
        bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.menu_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.menu_post -> {
                    startActivity(Intent(this, PostActivity::class.java))
                    finish()
                    true
                }
                R.id.profile -> true
                else -> false
            }

        }
    }

    private fun showImageSourceDialog() {
        val options = arrayOf("Ambil Foto (Kamera)", "Pilih dari Galeri")
        AlertDialog.Builder(this)
            .setTitle("Pilih Foto Profil")
            .setItems(options) { _, which ->
                if (which == 0) checkCameraPermission()
                else pickImage.launch("image/*")
            }
            .show()
    }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, it)
                showImage(bitmap)
                savePhotoBase64(bitmapToBase64(bitmap))
            }
        }

    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            bitmap?.let {
                showImage(it)
                savePhotoBase64(bitmapToBase64(it))
            }
        }

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) takePicture.launch(null)
            else Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show()
        }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            takePicture.launch(null)
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun showImage(bitmap: Bitmap) {
        Glide.with(this)
            .load(bitmap)
            .circleCrop()
            .into(imgProfile)

        imgProfile.setPadding(0, 0, 0, 0)
        imgProfile.scaleType = ImageView.ScaleType.CENTER_CROP
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val resized = resizeBitmap(bitmap, 600)
        val baos = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 50, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT)
    }

    private fun resizeBitmap(image: Bitmap, maxSize: Int): Bitmap {
        var width = image.width
        var height = image.height
        val ratio = width.toFloat() / height.toFloat()

        if (ratio > 1) {
            width = maxSize
            height = (width / ratio).toInt()
        } else {
            height = maxSize
            width = (height * ratio).toInt()
        }
        return Bitmap.createScaledBitmap(image, width, height, true)
    }

    private fun savePhotoBase64(base64: String) {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("users").document(uid)
            .update("photoUrl", base64)
            .addOnSuccessListener {
                Toast.makeText(this, "Foto profil tersimpan", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal simpan foto", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadUserProfile() {
        val user = auth.currentUser ?: return
        tvEmail.text = user.email

        firestore.collection("users").document(user.uid)
            .get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) return@addOnSuccessListener

                tvName.text =
                    doc.getString("username")
                        ?: doc.getString("name")
                                ?: "User"

                val base64 = doc.getString("photoUrl")
                if (!base64.isNullOrEmpty()) {
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    Glide.with(this)
                        .load(bytes)
                        .circleCrop()
                        .into(imgProfile)
                }
            }
    }

    private fun showEditNameDialog() {
        val input = EditText(this)
        input.setText(tvName.text)

        AlertDialog.Builder(this)
            .setTitle("Ubah Nama")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val uid = auth.currentUser?.uid ?: return@setPositiveButton
                val name = input.text.toString()

                firestore.collection("users").document(uid)
                    .update("username", name, "name", name)
                    .addOnSuccessListener {
                        tvName.text = name
                        Toast.makeText(this, "Nama diperbarui", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showReauthenticateDialog() {
        val input = EditText(this)
        input.hint = "Password lama"
        input.inputType =
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Password")
            .setView(input)
            .setPositiveButton("Verifikasi") { _, _ ->
                val user = auth.currentUser ?: return@setPositiveButton
                val credential =
                    EmailAuthProvider.getCredential(user.email!!, input.text.toString())

                user.reauthenticate(credential)
                    .addOnSuccessListener { showNewPasswordDialog() }
                    .addOnFailureListener {
                        Toast.makeText(this, "Password salah", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showNewPasswordDialog() {
        val input = EditText(this)
        input.hint = "Password baru"
        input.inputType =
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("Ganti Password")
            .setView(input)
            .setPositiveButton("Ganti") { _, _ ->
                auth.currentUser?.updatePassword(input.text.toString())
                    ?.addOnSuccessListener {
                        Toast.makeText(this, "Password diperbarui", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }


}
