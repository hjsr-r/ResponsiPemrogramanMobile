package com.example.tugaspmob

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

data class Post(
    var id: String = "",
    var userId: String = "",
    var authorName: String = "",
    @get:PropertyName("nama_barang") @set:PropertyName("nama_barang")
    var nama_barang: String = "",
    var deskripsi: String = "",
    var lokasi: String = "",
    var tanggal: String = "",
    var type: String = "",
    var kategori: String = "",
    var status: String = "active",
    var komentar: String? = null,
    @get:PropertyName("imageUrl") @set:PropertyName("imageUrl")
    var fotoUrl: String = ""
)