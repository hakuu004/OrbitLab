package com.orbit.orbitlab.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.orbit.orbitlab.data.AccountStatusException
import com.orbit.orbitlab.data.AuthRepository
import com.orbit.orbitlab.databinding.ActivityLoginBinding
import com.orbit.orbitlab.model.Status
import com.orbit.orbitlab.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding
    private val auth = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Sudah login sebelumnya? Validasi ulang statusnya.
        if (auth.isLoggedIn()) lifecycleScope.launch {
            setLoading(true)
            val user = runCatching { auth.fetchCurrentUser() }.getOrNull()
            when {
                user?.status == Status.APPROVED -> goMain()
                user != null -> { auth.logout(); showStatus(user.status) }
                else -> auth.logout()
            }
            setLoading(false)
        }

        b.btnLogin.setOnClickListener { doLogin() }
        b.tvRegister.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
    }

    private fun doLogin() {
        val email = b.etEmail.text.toString().trim()
        val pass = b.etPassword.text.toString()
        if (email.isEmpty() || pass.isEmpty()) {
            showMessage("Email dan kata sandi wajib diisi."); return
        }
        lifecycleScope.launch {
            setLoading(true)
            try {
                auth.login(email, pass)
                goMain()
            } catch (e: AccountStatusException) {
                showStatus(e.status)
            } catch (e: Exception) {
                showMessage("Gagal masuk: ${e.localizedMessage ?: "periksa email/kata sandi"}")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun showStatus(status: String) = showMessage(
        if (status == Status.REJECTED)
            "Pendaftaran akun Anda ditolak oleh Admin. Hubungi pengurus Divisi Networking."
        else
            "Akun Anda masih menunggu validasi Admin. Silakan coba lagi setelah disetujui."
    )

    private fun showMessage(msg: String) { b.tvStatus.text = msg; b.tvStatus.isVisible = true }
    private fun setLoading(on: Boolean) { b.progress.isVisible = on; b.btnLogin.isEnabled = !on }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
