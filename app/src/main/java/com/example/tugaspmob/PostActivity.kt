package com.example.tugaspmob

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.util.Calendar


class PostActivity : AppCompatActivity() {

    private lateinit var etTanggal: EditText
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var imgPreview: ImageView
    private var selectedBitmap: Bitmap? = null
    private lateinit var tvOverlay: TextView


    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val inputStream = contentResolver.openInputStream(uri)
            selectedBitmap = BitmapFactory.decodeStream(inputStream)
            imgPreview.setImageBitmap(selectedBitmap)

            tvOverlay.visibility = View.GONE
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        if (bitmap != null) {
            selectedBitmap = bitmap
            imgPreview.setImageBitmap(selectedBitmap)

            tvOverlay.visibility = View.GONE
        }
    }


    private val requestCameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            takePicture.launch(null)
        } else {
            Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show()
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        val etNama = findViewById<EditText>(R.id.etNamaBarang)
        val etDeskripsi = findViewById<EditText>(R.id.etDeskripsi)
        val etLokasi = findViewById<EditText>(R.id.etLokasi)
        etTanggal = findViewById(R.id.etTanggal)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)
        imgPreview = findViewById(R.id.imgPreview)
        tvOverlay = findViewById(R.id.tvOverlay)


        imgPreview.setOnClickListener {
            showImageSourceDialog()
        }

        etTanggal.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                this, { _, year, month, day ->
                    etTanggal.setText("$day/${month + 1}/$year")
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnSubmit.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val deskripsi = etDeskripsi.text.toString().trim()
            val lokasi = etLokasi.text.toString().trim()
            val tanggal = etTanggal.text.toString().trim()
            val type = intent.getStringExtra("POST_TYPE") ?: "lost"

            if (nama.isEmpty() || deskripsi.isEmpty() || lokasi.isEmpty() || tanggal.isEmpty()) {
                Toast.makeText(this, "Semua data wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            var imageString = ""
            if (selectedBitmap != null) {
                imageString = bitmapToBase64(selectedBitmap!!)
            }

            val kategoriFix = if (type == "found") "Ditemukan" else "Kehilangan"
            val userId = auth.currentUser?.uid ?: return@setOnClickListener

            firestore.collection("users").document(userId).get().addOnSuccessListener { document ->
                val userName = document.getString("username") ?: "Anonim"

                val postMap = hashMapOf(
                    "id" to "",
                    "userId" to userId,
                    "authorName" to userName,
                    "nama_barang" to nama,
                    "deskripsi" to deskripsi,
                    "lokasi" to lokasi,
                    "tanggal" to tanggal,
                    "type" to type,
                    "kategori" to kategoriFix,
                    "status" to "active",
                    "imageUrl" to imageString,
                    "timestamp" to FieldValue.serverTimestamp()
                )

                firestore.collection("barang").add(postMap)
                    .addOnSuccessListener { doc ->
                        doc.update("id", doc.id)
                        Toast.makeText(
                            this,
                            "Berhasil diposting ke: $kategoriFix",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.selectedItemId = R.id.menu_post
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menu_home -> {
                    startActivity(android.content.Intent(this, MainActivity::class.java))
                    finish();
                    true
                }

                R.id.menu_post -> true
                R.id.profile -> {
                    startActivity(android.content.Intent(this, ProfileActivity::class.java))
                    finish();
                    true
                }

                else -> false
            }
        }
    }

    private fun showImageSourceDialog() {
        val options = arrayOf("Ambil Foto (Kamera)", "Pilih dari Galeri")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Pilih Sumber Foto")
        builder.setItems(options) { _, which ->
            if (which == 0) {
                checkCameraPermissionAndOpen()
            } else {
                pickImage.launch("image/*")
            }
        }
        builder.show()
    }

    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            takePicture.launch(null)
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        val resizedBitmap = getResizedBitmap(bitmap, 600)
        resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 50, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    private fun getResizedBitmap(image: Bitmap, maxSize: Int): Bitmap {
        var width = image.width
        var height = image.height
        val bitmapRatio = width.toFloat() / height.toFloat()
        if (bitmapRatio > 1) {
            width = maxSize
            height = (width / bitmapRatio).toInt()
        } else {
            height = maxSize
            width = (height * bitmapRatio).toInt()
        }
        return Bitmap.createScaledBitmap(image, width, height, true)
    }
}

