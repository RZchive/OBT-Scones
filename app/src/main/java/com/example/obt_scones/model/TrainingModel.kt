package com.example.obt_scones.model

data class TrainingModel(
    val title: String,
    val category: String,
    val quota: String,
    val id: Long? = null,
    val status: String? = null
)
