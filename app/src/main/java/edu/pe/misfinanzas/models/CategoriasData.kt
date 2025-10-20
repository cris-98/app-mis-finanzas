package edu.pe.misfinanzas.models

object CategoriasData {
    val ALIMENTACION = Categoria(1, "Alimentación", "🍽", "#4CAF50", 800.0)
    val TRANSPORTE = Categoria(2, "Transporte", "🚌", "#2196F3", 300.0)
    val ENTRETENIMIENTO = Categoria(3, "Entretenimiento", "🎬", "#9C27B0", 200.0)
    val VIVIENDA = Categoria(4, "Vivienda", "🏠", "#F44336", 1500.0)
    val SALUD = Categoria(5, "Salud", "💊", "#F44336", 400.0)
    val CAFE = Categoria(6, "Café/Bebidas", "☕", "#795548", 150.0)
    val COMPRAS = Categoria(7, "Compras", "🛒", "#FF9800", 500.0)
    val OTROS = Categoria(8, "Otros", "📦", "#9E9E9E", 300.0)

    val TODAS = listOf(
        ALIMENTACION, TRANSPORTE, ENTRETENIMIENTO, VIVIENDA,
        SALUD, CAFE, COMPRAS, OTROS
    )

    fun obtenerPorId(id: Int): Categoria? = TODAS.find { it.id == id }
}