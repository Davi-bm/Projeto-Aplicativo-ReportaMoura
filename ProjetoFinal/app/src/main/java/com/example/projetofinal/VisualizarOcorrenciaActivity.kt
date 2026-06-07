package com.example.projetofinal

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class VisualizarOcorrenciaActivity : AppCompatActivity() {

    private lateinit var rvOcorrencias: RecyclerView
    private lateinit var spFilterStatus: Spinner
    private lateinit var spSortOrder: Spinner
    private lateinit var progressBar: ProgressBar
    
    private lateinit var adapter: OcorrenciaAdapter
    private val db = FirebaseFirestore.getInstance()
    private var allOcorrencias = mutableListOf<Ocorrencia>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_visualizar_ocorrencia)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        rvOcorrencias = findViewById(R.id.rvOcorrencias)
        spFilterStatus = findViewById(R.id.spFilterStatus)
        spSortOrder = findViewById(R.id.spSortOrder)
        progressBar = findViewById(R.id.progressBar)

        setupRecyclerView()
        setupSpinners()
        fetchOcorrencias()
    }

    private fun setupRecyclerView() {
        adapter = OcorrenciaAdapter(emptyList()) { ocorrencia, newStatus ->
            updateStatus(ocorrencia, newStatus)
        }
        rvOcorrencias.layoutManager = LinearLayoutManager(this)
        rvOcorrencias.adapter = adapter
    }

    private fun setupSpinners() {
        val filterOptions = arrayOf(
            getString(R.string.status_todos),
            getString(R.string.status_pendente),
            getString(R.string.status_em_andamento),
            getString(R.string.status_concluida)
        )
        val filterAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterOptions)
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spFilterStatus.adapter = filterAdapter

        val sortOptions = arrayOf(
            getString(R.string.ordem_decrescente),
            getString(R.string.ordem_crescente)
        )
        val sortAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sortOptions)
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spSortOrder.adapter = sortAdapter

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilterAndSort()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spFilterStatus.onItemSelectedListener = listener
        spSortOrder.onItemSelectedListener = listener
    }

    private fun fetchOcorrencias() {
        progressBar.visibility = View.VISIBLE
        db.collection("ocorrencias")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                progressBar.visibility = View.GONE
                if (e != null) {
                    Toast.makeText(this, "Erro ao carregar dados: ${e.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                allOcorrencias.clear()
                snapshots?.forEach { doc ->
                    val ocorrencia = doc.toObject(Ocorrencia::class.java)
                    allOcorrencias.add(ocorrencia)
                }
                applyFilterAndSort()
            }
    }

    private fun applyFilterAndSort() {
        val filterPos = spFilterStatus.selectedItemPosition
        val sortPos = spSortOrder.selectedItemPosition

        var filteredList = if (filterPos == 0) {
            allOcorrencias.toList()
        } else {
            val status = when (filterPos) {
                1 -> "pendente"
                2 -> "em andamento"
                3 -> "concluída"
                else -> ""
            }
            allOcorrencias.filter { it.status == status }
        }

        filteredList = if (sortPos == 1) {
            filteredList.sortedBy { it.timestamp }
        } else {
            filteredList.sortedByDescending { it.timestamp }
        }

        adapter.updateData(filteredList)
    }

    private fun updateStatus(ocorrencia: Ocorrencia, newStatus: String) {
        ocorrencia.id?.let { id ->
            db.collection("ocorrencias").document(id)
                .update("status", newStatus)
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Erro ao atualizar status: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
}