package com.example.financetrackerapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.financetrackerapp.databinding.ActivityProfileBinding
import com.google.android.material.navigation.NavigationBarView

class ProfileActivity : AppCompatActivity(), NavigationBarView.OnItemSelectedListener {
    private lateinit var binding: ActivityProfileBinding
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("FinanceTracker", MODE_PRIVATE)

        // Load user info
        loadUserInfo()

        // Setup logout button
        setupLogoutButton()

        // Setup Bottom Navigation
        binding.bottomNavigation.setOnItemSelectedListener(this)
        binding.bottomNavigation.selectedItemId = R.id.navigation_profile
    }

    private fun loadUserInfo() {
        val name = sharedPreferences.getString("user_name", "") ?: ""
        val email = sharedPreferences.getString("user_email", "") ?: ""

        binding.nameTextView.setText(name)
        binding.emailTextView.setText(email)
    }

    private fun setupLogoutButton() {
        binding.logoutButton.setOnClickListener {
            showLogoutConfirmationDialog()
        }
    }

    private fun showLogoutConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Logout") { _, _ ->
                performLogout()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performLogout() {
        try {
            // Clear only login-related data
            sharedPreferences.edit().apply {
                remove("isLoggedIn")
                remove("current_user")
                apply()
            }

            // Show success message
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()

            // Create a new task for login activity
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Error during logout: ${e.message}", Toast.LENGTH_SHORT).show()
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
                startActivity(Intent(this, SettingsActivity::class.java))
                finish()
                return true
            }
            R.id.navigation_profile -> {
                // Already in profile
                return true
            }
        }
        return false
    }
} 