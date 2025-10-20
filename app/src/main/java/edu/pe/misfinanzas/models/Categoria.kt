package edu.pe.misfinanzas.models

data class Categoria(
    val id: Int,
    val nombre: String,
    val icono: String,
    val color: String,
    val limitesMensual: Double
)