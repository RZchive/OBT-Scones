package com.example.obt_scones.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.obt_scones.R
import com.example.obt_scones.model.PesertaPelatihanModel
import com.example.obt_scones.utils.StatusPeserta

class PesertaPelatihanAdapter(
    private val list: List<PesertaPelatihanModel>,
    private val onItemClick: (PesertaPelatihanModel) -> Unit
) : RecyclerView.Adapter<PesertaPelatihanAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivFoto: ImageView = itemView.findViewById(R.id.ivFotoPeserta)
        val tvNama: TextView = itemView.findViewById(R.id.tvNamaPesertaPelatihan)
        val tvPelatihan: TextView = itemView.findViewById(R.id.tvPelatihanPeserta)
        val tvNilai: TextView = itemView.findViewById(R.id.tvNilaiPeserta)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatusPeserta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_peserta_pelatihan, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        val context = holder.itemView.context
        val status = StatusPeserta.from(item.status_peserta)

        holder.tvNama.text = item.tenaga_kerja?.nama ?: "Tanpa Nama"
        holder.tvPelatihan.text = item.pelatihan?.nama_pelatihan ?: "-"
        holder.tvNilai.text = "Nilai: ${StatusPeserta.teksNilai(item.nilai)}"

        holder.tvStatus.text = status.label
        holder.tvStatus.setTextColor(ContextCompat.getColor(context, status.textColor))
        holder.tvStatus.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, status.bgColor))

        // Foto peserta (jika ada), kalau tidak pakai foto tenaga kerja
        Glide.with(holder.itemView)
            .load(item.foto ?: item.tenaga_kerja?.foto)
            .placeholder(R.drawable.ic_avatar_placeholder)
            .error(R.drawable.ic_avatar_placeholder)
            .centerCrop()
            .into(holder.ivFoto)

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = list.size
}
