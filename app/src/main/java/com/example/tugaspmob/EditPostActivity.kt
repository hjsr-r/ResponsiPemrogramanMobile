package com.example.tugaspmob

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class EditPostActivity : AppCompatActivity() {

    private lateinit var etNama: EditText
    private lateinit var etLokasi: EditText
    private lateinit var etTanggal: EditText
    private lateinit var etDeskripsi: EditText
    private lateinit var btnSimpan: Button
    private lateinit var firestore: FirebaseFirestore
    private lateinit var postId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_post)

        firestore = FirebaseFirestore.getInstance()

        postId = intent.getStringExtra("POST_ID") ?: ""

        try {
            etNama = findViewById(R.id.etNamaBarang)
            etLokasi = findViewById(R.id.etLokasi)
            etTanggal = findViewById(R.id.etTanggal)
            etDeskripsi = findViewById(R.id.etDeskripsi)
            btnSimpan = findViewById(R.id.btnSimpan)

            if (postId.isEmpty()) {
                Toast.makeText(this, "Error: ID Postingan Kosong!", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            loadData()

        } catch (e: Exception) {
            Toast.makeText(this, "Kesalahan Layout: ${e.message}", Toast.LENGTH_LONG).show()
        }

        etTanggal.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d -> etTanggal.setText("$d/${m+1}/$y") },
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnSimpan.setOnClickListener { updateData() }
    }

    private fun loadData() {
        firestore.collection("barang").document(postId)
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    Toast.makeText(this, "Gagal memuat data", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (doc != null && doc.exists()) {
                    etNama.setText(doc.getString("nama_barang"))
                    etLokasi.setText(doc.getString("lokasi"))
                    etTanggal.setText(doc.getString("tanggal"))
                    etDeskripsi.setText(doc.getString("deskripsi"))

                } else {
                    Toast.makeText(this, "Data sudah dihapus", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
    }

    private fun updateData() {
        val namaVal = etNama.text.toString().trim()
        val lokasiVal = etLokasi.text.toString().trim()
        val tanggalVal = etTanggal.text.toString().trim()
        val deskripsiVal = etDeskripsi.text.toString().trim()

        if (namaVal.isEmpty() || lokasiVal.isEmpty() || tanggalVal.isEmpty() || deskripsiVal.isEmpty()) {
            Toast.makeText(this, "Semua data harus diisi!", Toast.LENGTH_SHORT).show()
            return
        }
        val map = mapOf(
            "nama_barang" to etNama.text.toString(),
            "lokasi" to etLokasi.text.toString(),
            "tanggal" to etTanggal.text.toString(),
            "deskripsi" to etDeskripsi.text.toString()
        )
        firestore.collection("barang").document(postId).update(map)
            .addOnSuccessListener {
                Toast.makeText(this, "Data diperbarui!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal update: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}