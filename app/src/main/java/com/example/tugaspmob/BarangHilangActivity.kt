package com.example.tugaspmob

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.auth.FirebaseAuth


class BarangHilangActivity : AppCompatActivity() {

    private lateinit var adapter: BarangHilangAdapter
    private val listBarang = mutableListOf<Post>()
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.struktur_barang_hilang)

        firestore = FirebaseFirestore.getInstance()

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menu_home -> {
                    startActivity(Intent(this, MainActivity::class.java));
                    finish();
                    true
                }

                R.id.menu_post -> {
                    val intent = Intent(this, PostActivity::class.java)
                    intent.putExtra("POST_TYPE", "lost")
                    startActivity(intent)
                    true
                }

                R.id.profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java));
                    finish();
                    true
                }
                else -> false
            }
        }

        val recyclerView = findViewById<RecyclerView>(R.id.rvBarangHilang)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            finish()
            return
        }
        val currentUserId = currentUser.uid

        firestore.collection("users")
            .document(currentUserId)
            .get()
            .addOnSuccessListener { doc ->

                val isAdmin = doc.getString("role") == "admin"

                adapter = BarangHilangAdapter(listBarang, isAdmin)
                recyclerView.adapter = adapter

                fetchDataBarangHilang()
            }

    }


    private fun fetchDataBarangHilang() {
        firestore.collection("barang")
            .whereEqualTo("kategori", "Kehilangan")
            .orderBy("status", Query.Direction.ASCENDING)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    listBarang.clear()
                    for (doc in snapshots) {
                        val post = doc.toObject(Post::class.java)
                        post.id = doc.id
                        listBarang.add(post)
                    }
                    adapter.notifyDataSetChanged()
                }
            }
    }
}