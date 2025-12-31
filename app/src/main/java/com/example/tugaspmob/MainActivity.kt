package com.example.tugaspmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.widget.ImageView
import android.widget.LinearLayout
import com.bumptech.glide.Glide


class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var tvUsername: TextView
    private lateinit var imgProfile: ImageView
    private lateinit var dashboardLayout: LinearLayout
    private lateinit var tvLostCount: TextView
    private lateinit var tvFoundCount: TextView




    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        dashboardLayout = findViewById(R.id.layoutDashboard)
        tvLostCount = findViewById(R.id.tvLostCount)
        tvFoundCount = findViewById(R.id.tvFoundCount)

        checkAdminAndLoadDashboard()


        val btnHilang = findViewById<Button>(R.id.btnHilang)
        btnHilang.setOnClickListener {
            startActivity(Intent(this, BarangHilangActivity::class.java))
        }

        val btnTemuan = findViewById<Button>(R.id.btnTemuan)
        btnTemuan.setOnClickListener {
            startActivity(Intent(this, BarangTemuanActivity::class.java))
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        tvUsername = findViewById(R.id.tvUsername)
        imgProfile = findViewById(R.id.imgProfile)


        loadUserInfo()

        bottomNav.selectedItemId = R.id.menu_home
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menu_home -> true
                R.id.menu_post -> {
                    val uid = auth.currentUser?.uid
                    if (uid != null) {
                        firestore.collection("users").document(uid).get()
                            .addOnSuccessListener { document ->
                                val role = document.getString("role") ?: "user"

                                val intent = Intent(this, PostActivity::class.java)
                                if (role == "admin") {
                                    intent.putExtra("POST_TYPE", "found")
                                    Toast.makeText(this, "Admin Mode: Barang Temuan", Toast.LENGTH_SHORT).show()
                                } else {
                                    intent.putExtra("POST_TYPE", "lost")
                                }

                                startActivity(intent)
                                true
                            }
                    } else {
                        startActivity(Intent(this, SignInActivity::class.java))
                    }
                    true
                }
                R.id.profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun loadUserInfo() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            firestore.collection("users").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        var name = document.getString("username")

                        if (name.isNullOrEmpty()) {
                            val email = document.getString("email") ?: ""
                            name = email.substringBefore("@")
                        }
                        val role = document.getString("role") ?: "user"

                        if (role == "admin") {
                            tvUsername.text = "Hello, $name 👋"
                        } else {
                            tvUsername.text = "Hello, $name 👋"
                        }

                        val photoBase64 = document.getString("photoUrl")


                        if (!photoBase64.isNullOrEmpty()) {
                            val decodedBytes = android.util.Base64.decode(photoBase64, android.util.Base64.DEFAULT)
                            val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)

                            Glide.with(this)
                                .load(bitmap)
                                .circleCrop()
                                .into(imgProfile)
                        }

                    }
                }
        }
    }

    private fun checkAdminAndLoadDashboard() {
        val uid = auth.currentUser?.uid ?: return

        firestore.collection("users").document(uid)
            .get()
            .addOnSuccessListener {
                val role = it.getString("role") ?: "user"
                if (role == "admin") {
                    dashboardLayout.visibility = View.VISIBLE
                    loadDashboardCount()
                }
            }
    }

    private fun loadDashboardCount() {

        firestore.collection("barang")
            .get()
            .addOnSuccessListener { result ->

                var lost = 0
                var found = 0

                for (doc in result.documents) {

                    val type = doc.getString("type")

                    if (type == "lost") {
                        lost++
                    } else if (type == "found") {
                        found++
                    }
                }

                tvLostCount.text = lost.toString()
                tvFoundCount.text = found.toString()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal load dashboard", Toast.LENGTH_SHORT).show()
            }
    }




}