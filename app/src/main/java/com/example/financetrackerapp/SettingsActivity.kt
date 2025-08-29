package com.example.financetrackerapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.example.financetrackerapp.databinding.ActivitySettingsBinding
import com.google.android.material.navigation.NavigationBarView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class SettingsActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var sharedPreferences: SharedPreferences
    private val currencies = arrayOf("USD", "EUR", "GBP", "JPY", "INR", "CAD", "AUD", "CHF", "CNY", "RUB")
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("FinanceTracker", MODE_PRIVATE)

        // Setup currency dropdown
        setupCurrencyDropdown()

        // Setup theme selection
        setupThemeSelection()

        // Setup data management buttons
        setupDataManagement()

        // Setup Bottom Navigation
        binding.bottomNavigation.setOnItemSelectedListener(this)
        binding.bottomNavigation.selectedItemId = R.id.navigation_settings
        binding.bottomNavigation.itemIconTintList = ContextCompat.getColorStateList(this, R.color.bottom_nav_colors)
        binding.bottomNavigation.itemTextColor = ContextCompat.getColorStateList(this, R.color.bottom_nav_colors)
    }

    private fun setupCurrencyDropdown() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, currencies)
        binding.currencyDropdown.setAdapter(adapter)

        // Set current currency
        val currentCurrency = sharedPreferences.getString("currency", "USD") ?: "USD"
        binding.currencyDropdown.setText(currentCurrency, false)

        // Save currency when selected
        binding.currencyDropdown.setOnItemClickListener { _, _, position, _ ->
            val selectedCurrency = currencies[position]
            sharedPreferences.edit().putString("currency", selectedCurrency).apply()
            Toast.makeText(this, "Currency updated to $selectedCurrency", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupThemeSelection() {
        // Set current theme
        val currentTheme = sharedPreferences.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        when (currentTheme) {
            AppCompatDelegate.MODE_NIGHT_NO -> binding.lightTheme.isChecked = true
            AppCompatDelegate.MODE_NIGHT_YES -> binding.darkTheme.isChecked = true
            else -> binding.systemTheme.isChecked = true
        }

        // Save theme when selected
        binding.themeRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            val themeMode = when (checkedId) {
                R.id.lightTheme -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.darkTheme -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            sharedPreferences.edit().putInt("theme_mode", themeMode).apply()
            AppCompatDelegate.setDefaultNightMode(themeMode)
            recreate() // Recreate the activity to apply the theme change
        }
    }

    private fun setupDataManagement() {
        binding.exportDataButton.setOnClickListener {
            backupData()
        }

        binding.importDataButton.setOnClickListener {
            showBackupSelectionDialog()
        }
    }

    private fun backupData() {
        try {
            // Create backup directory if it doesn't exist
            val backupDir = File(getExternalFilesDir(null), "backups")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }

            // Create backup file with timestamp
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val backupFile = File(backupDir, "finance_tracker_backup_$timestamp.json")

            // Get all data from SharedPreferences
            val data = sharedPreferences.all
            val backupData = BackupData(
                transactions = gson.fromJson(data["transactions"] as? String ?: "[]", object : TypeToken<List<Transaction>>() {}.type),
                monthlyBudget = data["monthly_budget"] as? Float ?: 0f,
                currency = data["currency"] as? String ?: "USD",
                themeMode = data["theme_mode"] as? Int ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            )

            // Write backup data to file
            FileOutputStream(backupFile).use { output ->
                output.write(gson.toJson(backupData).toByteArray())
            }

            Toast.makeText(this, "Backup created successfully at ${backupFile.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to create backup: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showBackupSelectionDialog() {
        val backupDir = File(getExternalFilesDir(null), "backups")
        if (!backupDir.exists() || backupDir.listFiles()?.isEmpty() == true) {
            Toast.makeText(this, "No backup files found", Toast.LENGTH_SHORT).show()
            return
        }

        val backupFiles = backupDir.listFiles()?.filter { it.name.startsWith("finance_tracker_backup_") }
            ?.sortedByDescending { it.lastModified() }

        if (backupFiles.isNullOrEmpty()) {
            Toast.makeText(this, "No backup files found", Toast.LENGTH_SHORT).show()
            return
        }

        val backupNames = backupFiles.map { file ->
            val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(file.lastModified()))
            "$date - ${file.name}"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select Backup to Restore")
            .setItems(backupNames) { _, which ->
                restoreData(backupFiles[which])
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun restoreData(backupFile: File) {
        try {
            // Read backup data
            val backupJson = FileInputStream(backupFile).bufferedReader().use { it.readText() }
            val backupData = gson.fromJson(backupJson, BackupData::class.java)

            // Show confirmation dialog
            AlertDialog.Builder(this)
                .setTitle("Confirm Restore")
                .setMessage("Are you sure you want to restore this backup? This will overwrite your current data.")
                .setPositiveButton("Restore") { _, _ ->
                    // Restore data to SharedPreferences
                    sharedPreferences.edit().apply {
                        putString("transactions", gson.toJson(backupData.transactions))
                        putFloat("monthly_budget", backupData.monthlyBudget)
                        putString("currency", backupData.currency)
                        putInt("theme_mode", backupData.themeMode)
                        apply()
                    }

                    // Update UI
                    setupCurrencyDropdown()
                    setupThemeSelection()

                    Toast.makeText(this, "Data restored successfully from ${backupFile.name}", Toast.LENGTH_LONG).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to restore data: ${e.message}", Toast.LENGTH_SHORT).show()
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
                startActivity(Intent(this, TransactionActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_budget -> {
                startActivity(Intent(this, BudgetActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_settings -> {
                // Already in settings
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

data class BackupData(
    val transactions: List<Transaction>,
    val monthlyBudget: Float,
    val currency: String,
    val themeMode: Int
) 