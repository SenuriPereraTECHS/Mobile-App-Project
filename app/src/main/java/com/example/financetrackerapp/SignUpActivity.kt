package com.example.financetrackerapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.TextUtils
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.financetrackerapp.databinding.ActivitySignUpBinding

class SignUpActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignUpBinding
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("FinanceTracker", MODE_PRIVATE)

        binding.buttonSignUp.setOnClickListener {
            val name = binding.editTextName.text.toString().trim()
            val email = binding.editTextEmail.text.toString().trim()
            val password = binding.editTextPassword.text.toString()
            val confirmPassword = binding.editTextConfirmPassword.text.toString()

            if (validateInputs(name, email, password, confirmPassword)) {
                if (registerUser(name, email, password)) {
                    Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()
                    navigateToLogin()
                } else {
                    Toast.makeText(this, "Email already registered", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.textViewLogin.setOnClickListener {
            navigateToLogin()
        }
    }

    private fun validateInputs(name: String, email: String, password: String, confirmPassword: String): Boolean {
        var isValid = true

        // Name validation
        if (name.isEmpty()) {
            binding.editTextName.error = "Name is required"
            isValid = false
        } else if (name.length < 2) {
            binding.editTextName.error = "Name must be at least 2 characters"
            isValid = false
        } else if (!name.matches(Regex("^[a-zA-Z ]+$"))) {
            binding.editTextName.error = "Name can only contain letters and spaces"
            isValid = false
        }

        // Email validation
        if (email.isEmpty()) {
            binding.editTextEmail.error = "Email is required"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.editTextEmail.error = "Please enter a valid email address"
            isValid = false
        }

        // Password validation
        if (password.isEmpty()) {
            binding.editTextPassword.error = "Password is required"
            isValid = false
        } else if (password.length < 8) {
            binding.editTextPassword.error = "Password must be at least 8 characters"
            isValid = false
        } else if (!password.matches(Regex("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=])(?=\\S+$).{8,}$"))) {
            binding.editTextPassword.error = "Password must contain at least one number, one uppercase letter, one lowercase letter, and one special character"
            isValid = false
        }

        // Confirm password validation
        if (confirmPassword.isEmpty()) {
            binding.editTextConfirmPassword.error = "Please confirm password"
            isValid = false
        } else if (password != confirmPassword) {
            binding.editTextConfirmPassword.error = "Passwords do not match"
            isValid = false
        }

        return isValid
    }

    private fun registerUser(name: String, email: String, password: String): Boolean {
        // Check if email already exists
        if (sharedPreferences.getString("user_email", "") == email) {
            return false
        }

        // Save user data
        sharedPreferences.edit().apply {
            putString("user_name", name)
            putString("user_email", email)
            putString("user_password", password)
            apply()
        }
        return true
    }

    private fun navigateToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
