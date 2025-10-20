package edu.pe.misfinanzas.models

data class Gasto(
    val id: Int = 0,
    val monto: Double,
    val categoriaId: Int,
    val descripcion: String,
    val fecha: String
)