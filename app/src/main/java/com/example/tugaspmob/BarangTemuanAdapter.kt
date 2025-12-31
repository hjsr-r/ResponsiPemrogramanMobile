package com.example.tugaspmob

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BarangTemuanAdapter(
    private val listBarang: List<Post>,
    private val isAdmin: Boolean
) : RecyclerView.Adapter<BarangTemuanAdapter.ViewHolder>() {

    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardView: CardView = view.findViewById(R.id.cardViewItem)

        val nama: TextView = view.findViewById(R.id.tvNamaBarang)
        val lokasi: TextView = view.findViewById(R.id.tvLokasi)
        val tanggal: TextView = view.findViewById(R.id.tvTanggal)
        val deskripsi: TextView = view.findViewById(R.id.tvSyarat)

        val imgBarang: ImageView = view.findViewById(R.id.imgBarang)
        val btnOptions: ImageView = view.findViewById(R.id.btnOptions)

        // 👉 Komentar
        val layoutKomentar: View = view.findViewById(R.id.layoutKomentar)
        val tvJumlahKomentar: TextView = view.findViewById(R.id.tvJumlahKomentar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_barang_temuan, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = listBarang[position]
        val postId = data.id
        val context = holder.itemView.context

        // ===== SET DATA =====
        holder.nama.text = data.nama_barang
        holder.lokasi.text = data.lokasi
        holder.tanggal.text = data.tanggal
        holder.deskripsi.text = data.deskripsi

        // ===== GAMBAR =====
        if (data.fotoUrl.isNotEmpty()) {
            try {
                val decoded = Base64.decode(data.fotoUrl, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                holder.imgBarang.setImageBitmap(bitmap)
            } catch (e: Exception) {
                holder.imgBarang.setImageResource(R.drawable.ic_box)
            }
        } else {
            holder.imgBarang.setImageResource(R.drawable.ic_box)
        }

        // ===== STATUS SELESAI =====
        if (data.status == "completed") {
            holder.cardView.setCardBackgroundColor(Color.parseColor("#E0E0E0"))
        } else {
            holder.cardView.setCardBackgroundColor(Color.WHITE)
        }

        // ===== KLIK TAMBAH KOMENTAR =====
        holder.layoutKomentar.setOnClickListener {
            val intent = Intent(context, DetailPostActivity::class.java)
            intent.putExtra("POST_ID", postId)
            intent.putExtra("OPEN_COMMENT", true)
            context.startActivity(intent)
        }

        // ===== JUMLAH KOMENTAR (REALTIME) =====
        FirebaseFirestore.getInstance()
            .collection("barang")
            .document(postId)
            .collection("comments")
            .addSnapshotListener { snapshot, _ ->
                val jumlah = snapshot?.size() ?: 0
                holder.tvJumlahKomentar.text = jumlah.toString()
                holder.tvJumlahKomentar.visibility =
                    if (jumlah == 0) View.GONE else View.VISIBLE
            }

        // ===== OPTIONS =====
        holder.btnOptions.setOnClickListener {

            val options = mutableListOf<String>()
            val isOwner = currentUserId == data.userId
            val isCompleted = data.status == "completed"

            if (isOwner || isAdmin) {
                if (!isCompleted) {
                    options.add("Edit")
                    options.add("Tandai Selesai")
                }
                options.add("Hapus")
            }

            AlertDialog.Builder(context)
                .setTitle("Options")
                .setItems(options.toTypedArray()) { _, which ->
                    when (options[which]) {

                        "Edit" -> {
                            val intent = Intent(context, EditPostActivity::class.java)
                            intent.putExtra("POST_ID", postId)
                            context.startActivity(intent)
                        }

                        "Tandai Selesai" -> {
                            FirebaseFirestore.getInstance()
                                .collection("barang")
                                .document(postId)
                                .update("status", "completed")
                                .addOnSuccessListener {
                                    Toast.makeText(
                                        context,
                                        "Barang ditandai selesai",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        }

                        "Hapus" -> {
                            AlertDialog.Builder(context)
                                .setTitle("Hapus")
                                .setMessage("Yakin hapus postingan ini?")
                                .setPositiveButton("Ya") { _, _ ->
                                    FirebaseFirestore.getInstance()
                                        .collection("barang")
                                        .document(postId)
                                        .delete()
                                        .addOnSuccessListener {
                                            Toast.makeText(
                                                context,
                                                "Postingan dihapus",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                }
                                .setNegativeButton("Batal", null)
                                .show()
                        }
                    }
                }
                .show()
        }
    }

    override fun getItemCount(): Int = listBarang.size
}
