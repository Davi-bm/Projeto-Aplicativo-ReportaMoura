package com.example.projetofinal

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OcorrenciaAdapter(
    private var ocorrencias: List<Ocorrencia>,
    private val onStatusChanged: (Ocorrencia, String) -> Unit
) : RecyclerView.Adapter<OcorrenciaAdapter.OcorrenciaViewHolder>() {

    class OcorrenciaViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivOcorrencia: ImageView = view.findViewById(R.id.ivOcorrencia)
        val tvTitulo: TextView = view.findViewById(R.id.tvTitulo)
        val tvDescricao: TextView = view.findViewById(R.id.tvDescricao)
        val tvData: TextView = view.findViewById(R.id.tvData)
        val ibMapa: ImageButton = view.findViewById(R.id.ibMapa)
        val spStatus: Spinner = view.findViewById(R.id.spStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OcorrenciaViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ocorrencia, parent, false)
        return OcorrenciaViewHolder(view)
    }

    override fun onBindViewHolder(holder: OcorrenciaViewHolder, position: Int) {
        val ocorrencia = ocorrencias[position]
        
        holder.tvTitulo.text = ocorrencia.titulo
        holder.tvDescricao.text = ocorrencia.descricao
        
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        holder.tvData.text = sdf.format(Date(ocorrencia.timestamp))

        if (ocorrencia.imagemBase64.isNotEmpty()) {
            try {
                val imageBytes = Base64.decode(ocorrencia.imagemBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                holder.ivOcorrencia.setImageBitmap(bitmap)
            } catch (e: Exception) {
                holder.ivOcorrencia.setImageResource(android.R.drawable.ic_menu_report_image)
            }
        }

        val context = holder.itemView.context
        val statusOptions = arrayOf(
            context.getString(R.string.status_pendente),
            context.getString(R.string.status_em_andamento),
            context.getString(R.string.status_concluida)
        )
        val adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, statusOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        holder.spStatus.adapter = adapter

        val currentStatusIndex = when (ocorrencia.status) {
            "pendente" -> 0
            "em andamento" -> 1
            "concluída" -> 2
            else -> 0
        }
        holder.spStatus.setSelection(currentStatusIndex, false)

        holder.spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                val newStatus = when (pos) {
                    0 -> "pendente"
                    1 -> "em andamento"
                    2 -> "concluída"
                    else -> "pendente"
                }
                if (newStatus != ocorrencia.status) {
                    onStatusChanged(ocorrencia, newStatus)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        holder.ibMapa.setOnClickListener {
            val gmmIntentUri = Uri.parse("geo:0,0?q=${ocorrencia.latitude},${ocorrencia.longitude}(${ocorrencia.titulo})")
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            context.startActivity(mapIntent)
        }
    }

    override fun getItemCount() = ocorrencias.size

    fun updateData(newList: List<Ocorrencia>) {
        ocorrencias = newList
        notifyDataSetChanged()
    }
}