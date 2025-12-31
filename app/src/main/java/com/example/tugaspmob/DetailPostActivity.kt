package com.example.tugaspmob

import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.util.Base64
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class DetailPostActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: CommentAdapter
    private val commentList = mutableListOf<Comment>()
    private var barangId: String = ""
    private lateinit var imgDetail: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_post)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        barangId = intent.getStringExtra("POST_ID") ?: ""

        val rvKomentar = findViewById<RecyclerView>(R.id.rvKomentar)
        val btnKirim = findViewById<ImageButton>(R.id.btnKirimKomentar)
        val etKomentar = findViewById<EditText>(R.id.etKomentar)
        imgDetail = findViewById(R.id.imgDetailPreview)

        adapter = CommentAdapter(commentList)
        rvKomentar.layoutManager = LinearLayoutManager(this)
        rvKomentar.adapter = adapter

        if (barangId.isNotEmpty()) {
            loadDetail()
            loadComments()
        }

        btnKirim.setOnClickListener {
            val text = etKomentar.text.toString().trim()
            if (text.isNotEmpty() && auth.currentUser != null) {
                val uid = auth.currentUser!!.uid
                firestore.collection("users").document(uid).get().addOnSuccessListener { userDoc ->
                    val name = userDoc.getString("username") ?: "Anonim"
                    val commentMap = hashMapOf(
                        "userId" to uid,
                        "userName" to name,
                        "text" to text,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                    firestore.collection("barang")
                        .document(barangId).collection("komentar")
                        .add(commentMap).addOnSuccessListener {
                            etKomentar.setText("")
                        }
                }
            }
        }
    }

    private fun loadDetail() {
        firestore.collection("barang").document(barangId)
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    findViewById<TextView>(R.id.tvDetailNama).text = doc.getString("nama_barang")
                    findViewById<TextView>(R.id.tvDetailDeskripsi).text = doc.getString("deskripsi")
                    findViewById<TextView>(R.id.tvDetailLokasi).text = "Lokasi: ${doc.getString("lokasi")}"
                    findViewById<TextView>(R.id.tvDetailTanggal).text = "Tanggal: ${doc.getString("tanggal")}"
                    val imageString = doc.getString("imageUrl")

                    if (!imageString.isNullOrEmpty()) {
                        try {
                            val decodedString = Base64.decode(imageString, Base64.DEFAULT)
                            val decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.size)
                            imgDetail.setImageBitmap(decodedByte)
                        } catch (e: Exception) {
                            imgDetail.setImageResource(R.drawable.ic_launcher_background)
                        }
                    } else {
                    }
                }
            }
    }

    private fun loadComments() {
        firestore.collection("barang").document(barangId).collection("komentar")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, _ ->
                commentList.clear()
                snapshots?.forEach { doc ->
                    val c = Comment(
                        id = doc.id,
                        userId = doc.getString("userId") ?: "",
                        userName = doc.getString("userName") ?: "",
                        text = doc.getString("text") ?: "",
                        timestamp = doc.getDate("timestamp")?.time ?: 0L
                    )
                    commentList.add(c)
                }
                adapter.notifyDataSetChanged()
            }
    }
}