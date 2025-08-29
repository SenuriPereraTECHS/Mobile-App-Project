package com.example.financetrackerapp

import android.Manifest
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationBarView
import android.text.format.DateFormat
import android.icu.util.Calendar
import org.json.JSONArray
import org.json.JSONObject
import com.example.financetrackerapp.databinding.ActivityTransactionBinding
import com.example.financetrackerapp.databinding.DialogAddTransactionBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.text.SimpleDateFormat
import java.util.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class TransactionActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var transactionsRecyclerView: RecyclerView
    private lateinit var addTransactionFab: FloatingActionButton
    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var bottomNavigationView: BottomNavigationView
    private val transactions = mutableListOf<Transaction>()
    private val calendar = Calendar.getInstance()
    private lateinit var binding: ActivityTransactionBinding
    private val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTransactionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("FinanceTracker", MODE_PRIVATE)

        // Initialize views
        transactionsRecyclerView = binding.transactionsRecyclerView
        addTransactionFab = binding.addTransactionFab
        bottomNavigationView = binding.bottomNavigationView

        // Setup RecyclerView
        transactionAdapter = TransactionAdapter(
            transactions,
            onItemClick = { transaction ->
                showTransactionDialog(transaction)
            },
            onEditClick = { transaction ->
                showTransactionDialog(transaction)
            },
            onDeleteClick = { transaction ->
                showDeleteConfirmationDialog(transaction)
            }
        )
        transactionsRecyclerView.layoutManager = LinearLayoutManager(this)
        transactionsRecyclerView.adapter = transactionAdapter

        // Load transactions
        loadTransactions()

        // Setup FAB
        addTransactionFab.setOnClickListener {
            showAddTransactionDialog()
        }

        // Setup Bottom Navigation
        bottomNavigationView.setOnItemSelectedListener(this)
        bottomNavigationView.selectedItemId = R.id.navigation_transactions
        bottomNavigationView.itemIconTintList = ContextCompat.getColorStateList(this, R.color.bottom_nav_colors)
        bottomNavigationView.itemTextColor = ContextCompat.getColorStateList(this, R.color.bottom_nav_colors)

        // Create notification channel and request permission
        createNotificationChannel()
        requestNotificationPermission()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Permission already granted
                }
                ActivityCompat.shouldShowRequestPermissionRationale(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) -> {
                    // Show explanation dialog
                    AlertDialog.Builder(this)
                        .setTitle("Notification Permission")
                        .setMessage("This app needs notification permission to show transaction updates.")
                        .setPositiveButton("OK") { _, _ ->
                            ActivityCompat.requestPermissions(
                                this,
                                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                NOTIFICATION_PERMISSION_REQUEST_CODE
                            )
                        }
                        .setNegativeButton("Cancel", null)
                        .create()
                        .show()
                }
                else -> {
                    // Request permission directly
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        NOTIFICATION_PERMISSION_REQUEST_CODE
                    )
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            NOTIFICATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted
                } else {
                    Toast.makeText(
                        this,
                        "Notification permission denied. Some features may not work properly.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.navigation_home -> {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_transactions -> {
                // Already in TransactionActivity
                return true
            }
            R.id.navigation_budget -> {
                startActivity(Intent(this, BudgetActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                finish()
                return true
            }
        }
        return false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Transaction Notifications"
            val descriptionText = "Notifications for transaction updates"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel("transaction_channel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showNotification(title: String, message: String) {
        val builder = NotificationCompat.Builder(this, "transaction_channel")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, builder.build())
    }

    private fun loadTransactions() {
        val transactionsJson = sharedPreferences.getString("transactions", null)
        if (transactionsJson != null) {
            val type = object : TypeToken<List<Transaction>>() {}.type
            val loadedTransactions = gson.fromJson<List<Transaction>>(transactionsJson, type)
            transactions.clear()
            transactions.addAll(loadedTransactions)
            transactionAdapter.notifyDataSetChanged()
        }
    }

    private fun saveTransactions() {
        val transactionsJson = gson.toJson(transactions)
        sharedPreferences.edit().apply {
            putString("transactions", transactionsJson)
            apply()
        }
        // Update MainActivity balance
        updateMainActivityBalance()
    }

    private fun updateMainActivityBalance() {
        // Calculate totals
        val totalIncome = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount.toDouble() }
            .toFloat()
        
        val totalExpenses = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount.toDouble() }
            .toFloat()
        
        val totalBalance = totalIncome - totalExpenses

        // Save to SharedPreferences
        sharedPreferences.edit().apply {
            putFloat("total_balance", totalBalance)
            putFloat("total_income", totalIncome)
            putFloat("total_expenses", totalExpenses)
            apply()
        }
    }

    private fun showDeleteConfirmationDialog(transaction: Transaction) {
        AlertDialog.Builder(this)
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete this transaction?")
            .setPositiveButton("Delete") { _, _ ->
                val position = transactions.indexOf(transaction)
                if (position != -1) {
                    transactions.removeAt(position)
                    transactionAdapter.notifyItemRemoved(position)
                    saveTransactions()
                    Toast.makeText(this, "Transaction deleted", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
            .show()
    }

    private fun showTransactionDialog(transaction: Transaction?) {
        val dialog = BottomSheetDialog(this)
        val dialogBinding = DialogAddTransactionBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        // Setup category dropdown
        val categories = arrayOf(
            "Food & Dining",
            "Shopping",
            "Transportation",
            "Bills & Utilities",
            "Entertainment",
            "Healthcare",
            "Education",
            "Travel",
            "Salary",
            "Investments",
            "Other"
        )
        val categoryAdapter = ArrayAdapter(this, R.layout.dropdown_menu_item, categories)
        dialogBinding.categoryAutoComplete.setAdapter(categoryAdapter)
        dialogBinding.categoryAutoComplete.setOnItemClickListener { _, _, position, _ ->
            dialogBinding.categoryAutoComplete.setText(categories[position], false)
        }

        // Setup date picker
        val calendar = Calendar.getInstance()
        dialogBinding.editTextDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    dialogBinding.editTextDate.setText(dateFormat.format(calendar.time))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        // Fill in existing data if editing
        transaction?.let {
            dialogBinding.editTextTitle.setText(it.title)
            dialogBinding.editTextAmount.setText(it.amount.toString())
            dialogBinding.categoryAutoComplete.setText(it.category, false)
            dialogBinding.editTextDate.setText(it.date)
            dialogBinding.editTextNotes.setText(it.notes)
            dialogBinding.radioGroupType.check(
                if (it.type == TransactionType.INCOME) R.id.radioIncome else R.id.radioExpense
            )
        }

        dialogBinding.buttonSave.setOnClickListener {
            val title = dialogBinding.editTextTitle.text.toString()
            val amount = dialogBinding.editTextAmount.text.toString()
            val category = dialogBinding.categoryAutoComplete.text.toString()
            val date = dialogBinding.editTextDate.text.toString()
            val notes = dialogBinding.editTextNotes.text.toString()
            val type = if (dialogBinding.radioIncome.isChecked) TransactionType.INCOME else TransactionType.EXPENSE

            if (title.isNotEmpty() && amount.isNotEmpty() && category.isNotEmpty() && date.isNotEmpty()) {
                val newTransaction = Transaction(
                    id = transaction?.id ?: System.currentTimeMillis(),
                    title = title,
                    amount = amount.toFloat(),
                    type = type,
                    category = category,
                    date = date,
                    notes = notes
                )

                if (transaction == null) {
                    // Add new transaction
                    transactions.add(newTransaction)
                    transactionAdapter.notifyItemInserted(transactions.size - 1)
                    Toast.makeText(this, "Transaction added successfully", Toast.LENGTH_SHORT).show()
                } else {
                    // Update existing transaction
                    val position = transactions.indexOf(transaction)
                    if (position != -1) {
                        transactions[position] = newTransaction
                        transactionAdapter.notifyItemChanged(position)
                        Toast.makeText(this, "Transaction updated successfully", Toast.LENGTH_SHORT).show()
                    }
                }

                saveTransactions()
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun showAddTransactionDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogBinding = DialogAddTransactionBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        // Setup category dropdown
        val categories = arrayOf(
            "Food & Dining",
            "Shopping",
            "Transportation",
            "Bills & Utilities",
            "Entertainment",
            "Healthcare",
            "Education",
            "Travel",
            "Salary",
            "Investments",
            "Other"
        )
        val categoryAdapter = ArrayAdapter(this, R.layout.dropdown_menu_item, categories)
        dialogBinding.categoryAutoComplete.setAdapter(categoryAdapter)
        dialogBinding.categoryAutoComplete.setOnItemClickListener { _, _, position, _ ->
            dialogBinding.categoryAutoComplete.setText(categories[position], false)
        }

        // Setup date picker
        val calendar = Calendar.getInstance()
        dialogBinding.editTextDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    dialogBinding.editTextDate.setText(dateFormat.format(calendar.time))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        dialogBinding.buttonSave.setOnClickListener {
            val title = dialogBinding.editTextTitle.text.toString()
            val amount = dialogBinding.editTextAmount.text.toString()
            val category = dialogBinding.categoryAutoComplete.text.toString()
            val date = dialogBinding.editTextDate.text.toString()
            val notes = dialogBinding.editTextNotes.text.toString()
            val type = if (dialogBinding.radioIncome.isChecked) TransactionType.INCOME else TransactionType.EXPENSE

            if (title.isNotEmpty() && amount.isNotEmpty() && category.isNotEmpty() && date.isNotEmpty()) {
                val transaction = Transaction(
                    id = System.currentTimeMillis(),
                    title = title,
                    amount = amount.toFloat(),
                    type = type,
                    category = category,
                    date = date,
                    notes = notes
                )
                transactions.add(transaction)
                transactionAdapter.notifyItemInserted(transactions.size - 1)
                saveTransactions()
                dialog.dismiss()
                Toast.makeText(this, "Transaction added successfully", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }
} 