package com.orbit.orbitlab.ui.auth

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.orbit.orbitlab.data.AuthRepository
import com.orbit.orbitlab.databinding.ActivityRegisterBinding
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var b: ActivityRegisterBinding
    private val auth = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnRegister.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            val pass = b.etPassword.text.toString()
            val role = if (b.rbPengurus.isChecked) Role.PENGURUS else Role.ANGGOTA
            if (name.isEmpty() || email.isEmpty() || pass.length < 6) {
                toast("Lengkapi data; kata sandi minimal 6 karakter."); return@setOnClickListener
            }
            lifecycleScope.launch {
                b.progress.isVisible = true; b.btnRegister.isEnabled = false
                try {
                    auth.register(name, email, pass, role)
                    toast("Pendaftaran terkirim. Menunggu validasi Admin.")
                    finish()
                } catch (e: Exception) {
                    toast("Gagal mendaftar: ${e.localizedMessage}")
                } finally {
                    b.progress.isVisible = false; b.btnRegister.isEnabled = true
                }
            }
        }
    }
}
