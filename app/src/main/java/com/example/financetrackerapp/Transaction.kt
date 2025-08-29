package com.example.financetrackerapp

import java.io.Serializable

enum class TransactionType {
    INCOME,
    EXPENSE
}

data class Transaction(
    val id: Long,
    val title: String,
    val amount: Float,
    val category: String,
    val date: String,
    val notes: String,
    val type: TransactionType
) : Serializable 