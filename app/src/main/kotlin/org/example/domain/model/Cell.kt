package org.example.domain.model

/** Ячейка/клетка птицы (таблица cells). */
data class Cell(
    val id: String,
    val factoryId: String,
    val number: Int,
    val status: String,
)
