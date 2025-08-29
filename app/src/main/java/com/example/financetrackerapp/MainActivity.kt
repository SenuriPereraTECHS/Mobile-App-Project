package com.example.financetrackerapp

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.financetrackerapp.databinding.ActivityMainBinding
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.NumberFormat
import java.util.*
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate

class MainActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var binding: ActivityMainBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var totalBalance: Float = 0f
    private var totalIncome: Float = 0f
    private var totalExpenses: Float = 0f
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("FinanceTracker", MODE_PRIVATE)

        // Load and display balances
        loadBalances()
        updateBalanceViews()

        // Setup pie chart
        setupPieChart()

        // Setup Bottom Navigation
        binding.bottomNavigation.setOnItemSelectedListener(this)
        binding.bottomNavigation.selectedItemId = R.id.navigation_home
    }

    private fun loadBalances() {
        // Load transactions
        val transactionsJson = sharedPreferences.getString("transactions", null)
        if (transactionsJson != null) {
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = gson.fromJson<List<Transaction>>(transactionsJson, type)
            
            // Calculate totals
            totalIncome = transactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amount.toDouble() }
                .toFloat()
            
            totalExpenses = transactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amount.toDouble() }
                .toFloat()
            
            totalBalance = totalIncome - totalExpenses
        }
    }

    private fun updateBalanceViews() {
        // Format and display balances
        val currencyFormat = NumberFormat.getCurrencyInstance()
        
        binding.totalBalanceText.text = currencyFormat.format(totalBalance)
        binding.totalIncomeText.text = currencyFormat.format(totalIncome)
        binding.totalExpensesText.text = currencyFormat.format(totalExpenses)
        
        // Set text colors based on balance
        binding.totalBalanceText.setTextColor(
            ContextCompat.getColor(
                this,
                if (totalBalance >= 0) R.color.income_green
                else R.color.expense_red
            )
        )
    }

    private fun setupPieChart() {
        val transactionsJson = sharedPreferences.getString("transactions", null)
        if (transactionsJson != null) {
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = gson.fromJson<List<Transaction>>(transactionsJson, type)
            
            var totalIncome = 0.0
            var totalExpenses = 0.0
            
            transactions.forEach { transaction ->
                when (transaction.type) {
                    TransactionType.INCOME -> totalIncome += transaction.amount
                    TransactionType.EXPENSE -> totalExpenses += transaction.amount
                }
            }

            // Create pie chart entries
            val entries = listOf(
                PieEntry(totalIncome.toFloat(), "Income"),
                PieEntry(totalExpenses.toFloat(), "Expenses")
            )

            // Create dataset
            val dataSet = PieDataSet(entries, "Income vs Expenses")
            dataSet.colors = listOf(
                resources.getColor(R.color.income_green, theme),
                resources.getColor(R.color.expense_red, theme)
            )

            // Configure chart
            binding.pieChart.apply {
                data = PieData(dataSet)
                description.isEnabled = false
                isDrawHoleEnabled = true
                setHoleColor(Color.WHITE)
                setTransparentCircleRadius(30f)
                setDrawEntryLabels(false)
                legend.isEnabled = true
                setEntryLabelTextSize(12f)
                setEntryLabelColor(Color.BLACK)
                animateY(1000)
                invalidate()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload balances when returning to MainActivity
        loadBalances()
        updateBalanceViews()
        setupPieChart()
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.navigation_home -> {
                // Already in home
                return true
            }
            R.id.navigation_transactions -> {
                startActivity(Intent(this, TransactionActivity::class.java))
                return true
            }
            R.id.navigation_budget -> {
                startActivity(Intent(this, BudgetActivity::class.java))
                return true
            }
            R.id.navigation_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                return true
            }
            R.id.navigation_profile -> {
                startActivity(Intent(this, ProfileActivity::class.java))
                return true
            }
        }
        return false
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun logout() {
        sharedPreferences.edit().apply {
            putBoolean("isLoggedIn", false)
            putString("current_user", "")
            apply()
        }
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}