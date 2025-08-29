package com.example.financetrackerapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.financetrackerapp.databinding.ActivityBudgetBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.navigation.NavigationBarView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class BudgetActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var binding: ActivityBudgetBinding
    private lateinit var sharedPreferences: SharedPreferences
    private val gson = Gson()
    private var monthlyBudget: Float = 0f
    private var currentMonthExpenses: Float = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBudgetBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("FinanceTracker", MODE_PRIVATE)

        // Load saved budget and expenses
        loadBudgetData()
        loadCurrentMonthExpenses()

        // Setup save button
        binding.saveBudgetButton.setOnClickListener {
            saveBudget()
        }

        // Setup Bottom Navigation
        binding.bottomNavigation.setOnItemSelectedListener(this)
        binding.bottomNavigation.selectedItemId = R.id.navigation_budget

        // Update UI
        updateBudgetUI()
        setupChart()
    }

    private fun loadBudgetData() {
        monthlyBudget = sharedPreferences.getFloat("monthly_budget", 0f)
        binding.budgetAmountInput.setText(monthlyBudget.toString())
    }

    private fun loadCurrentMonthExpenses() {
        val transactionsJson = sharedPreferences.getString("transactions", null)
        if (transactionsJson != null) {
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = gson.fromJson<List<Transaction>>(transactionsJson, type)
            
            // Get current month and year
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH)
            val currentYear = calendar.get(Calendar.YEAR)
            
            // Calculate expenses for current month
            currentMonthExpenses = transactions
                .filter { 
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val transactionDate = dateFormat.parse(it.date)
                    val transactionCalendar = Calendar.getInstance().apply {
                        time = transactionDate
                    }
                    transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                    transactionCalendar.get(Calendar.YEAR) == currentYear &&
                    it.type == TransactionType.EXPENSE
                }
                .sumOf { it.amount.toDouble() }
                .toFloat()
        }
    }

    private fun saveBudget() {
        val budgetAmount = binding.budgetAmountInput.text.toString().toFloatOrNull()
        if (budgetAmount != null && budgetAmount > 0) {
            monthlyBudget = budgetAmount
            sharedPreferences.edit().putFloat("monthly_budget", monthlyBudget).apply()
            updateBudgetUI()
            Toast.makeText(this, "Budget saved successfully", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Please enter a valid budget amount", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateBudgetUI() {
        val currencyFormat = NumberFormat.getCurrencyInstance()
        
        // Update progress
        val progress = if (monthlyBudget > 0) {
            (currentMonthExpenses / monthlyBudget * 100).toInt()
        } else {
            0
        }
        
        binding.budgetProgressText.text = "$progress% of budget used"
        binding.budgetProgressBar.progress = progress
        
        // Update remaining budget
        val remainingBudget = monthlyBudget - currentMonthExpenses
        binding.remainingBudgetText.text = "Remaining: ${currencyFormat.format(remainingBudget)}"
    }

    private fun setupChart() {
        val chart = binding.budgetChart
        
        // Configure chart appearance
        chart.description.isEnabled = false
        chart.setDrawGridBackground(false)
        chart.setDrawBarShadow(false)
        chart.setDrawValueAboveBar(true)
        
        // Configure X axis
        val xAxis = chart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.valueFormatter = IndexAxisValueFormatter(arrayOf("Budget", "Expenses"))
        
        // Configure Y axis
        val leftAxis = chart.axisLeft
        leftAxis.setDrawGridLines(true)
        leftAxis.axisMinimum = 0f
        
        val rightAxis = chart.axisRight
        rightAxis.isEnabled = false
        
        // Create data entries
        val entries = ArrayList<BarEntry>()
        entries.add(BarEntry(0f, monthlyBudget))
        entries.add(BarEntry(1f, currentMonthExpenses))
        
        // Create dataset
        val dataSet = BarDataSet(entries, "Budget vs Expenses")
        dataSet.colors = listOf(
            resources.getColor(R.color.income_green, theme),
            resources.getColor(R.color.expense_red, theme)
        )
        
        // Set data
        val data = BarData(dataSet)
        data.barWidth = 0.3f
        chart.data = data
        chart.invalidate()
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.navigation_home -> {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_transactions -> {
                startActivity(Intent(this, TransactionActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_budget -> {
                // Already in budget
                return true
            }
            R.id.navigation_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_profile -> {
                startActivity(Intent(this, ProfileActivity::class.java))
                finish()
                return true
            }
        }
        return false
    }
} 