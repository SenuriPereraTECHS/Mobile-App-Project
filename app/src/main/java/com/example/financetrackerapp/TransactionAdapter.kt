package com.example.financetrackerapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter(
    private val transactions: MutableList<Transaction>,
    private val onItemClick: (Transaction) -> Unit,
    private val onEditClick: (Transaction) -> Unit,
    private val onDeleteClick: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title = view.findViewById<TextView>(R.id.transactionTitle)
        val date = view.findViewById<TextView>(R.id.transactionDate)
        val category = view.findViewById<TextView>(R.id.transactionCategory)
        val amount = view.findViewById<TextView>(R.id.transactionAmount)
        val btnEdit = view.findViewById<ImageButton>(R.id.btnEdit)
        val btnDelete = view.findViewById<ImageButton>(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]
        holder.title.text = transaction.title
        holder.date.text = transaction.date
        holder.category.text = transaction.category
        holder.amount.text = "${if (transaction.type == TransactionType.INCOME) "+" else "-"}${transaction.amount}"
        holder.amount.setTextColor(
            holder.itemView.context.getColor(
                if (transaction.type == TransactionType.INCOME) android.R.color.holo_green_dark
                else android.R.color.holo_red_dark
            )
        )

        holder.itemView.setOnClickListener { onItemClick(transaction) }
        holder.btnEdit.setOnClickListener { onEditClick(transaction) }
        holder.btnDelete.setOnClickListener { onDeleteClick(transaction) }
    }

    override fun getItemCount() = transactions.size

    fun removeTransaction(position: Int) {
        transactions.removeAt(position)
        notifyItemRemoved(position)
    }

    fun updateTransaction(position: Int, transaction: Transaction) {
        transactions[position] = transaction
        notifyItemChanged(position)
    }
} 