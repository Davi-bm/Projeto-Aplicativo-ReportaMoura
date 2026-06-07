package com.example.projetofinal

import com.google.firebase.firestore.DocumentId

data class Ocorrencia(
    @DocumentId
    val id: String? = null,
    val titulo: String = "",
    val descricao: String = "",
    val imagemBase64: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = "pendente",
    val timestamp: Long = 0L
)