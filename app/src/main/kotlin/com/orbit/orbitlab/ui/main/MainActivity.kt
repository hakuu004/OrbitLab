package com.orbit.orbitlab.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.orbit.orbitlab.R
import com.orbit.orbitlab.data.AuthRepository
import com.orbit.orbitlab.data.ModuleRepository
import com.orbit.orbitlab.databinding.ActivityMainBinding
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.model.Status
import com.orbit.orbitlab.ui.attendance.AttendanceFragment
import com.orbit.orbitlab.ui.auth.LoginActivity
import com.orbit.orbitlab.ui.chat.ChatFragment
import com.orbit.orbitlab.ui.elearning.ELearningFragment
import com.orbit.orbitlab.ui.home.HomeFragment
import com.orbit.orbitlab.ui.manage.ManageFragment
import com.orbit.orbitlab.ui.profile.ProfileFragment
import com.orbit.orbitlab.util.Session
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        // null = jangan pulihkan fragment lama; user di-load ulang dulu sebelum fragment dibuat.
        super.onCreate(null)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)

        lifecycleScope.launch {
            val auth = AuthRepository()
            val user = runCatching { auth.fetchCurrentUser() }.getOrNull()
            if ((user == null) || (user.status != Status.APPROVED)) {
                auth.logout(); Session.user = null
                startActivity(Intent(this@MainActivity, LoginActivity::class.java))
                finish(); return@launch
            }
            Session.user = user
            if (user.isStaff) runCatching { ModuleRepository().seedIfEmpty() }
            setupNav(user)
            invalidateOptionsMenu()
        }
    }

    private fun setupNav(user: AppUser) {
        b.bottomNav.inflateMenu(
            if (user.role == Role.ANGGOTA) R.menu.bottom_nav_member else R.menu.bottom_nav_staff,
        )
        b.bottomNav.setOnItemSelectedListener { show(it.itemId); true }
        b.bottomNav.selectedItemId = R.id.nav_home
    }

    private fun show(id: Int) {
        val (title, fragment) = when (id) {
            R.id.nav_elearning -> "E-Learning" to ELearningFragment()
            R.id.nav_attendance -> "Absensi" to AttendanceFragment()
            R.id.nav_chat -> "Live Chat Lab" to ChatFragment()
            R.id.nav_manage -> "Kelola" to ManageFragment()
            R.id.nav_profile -> "Profil" to ProfileFragment()
            else -> "OrbitLab" to HomeFragment()
        }
        supportActionBar?.title = title
        replace(fragment)
    }

    private fun replace(f: Fragment) =
        supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()

    /** Dipanggil fragment untuk berpindah tab (juga untuk Profil milik staff yang ada di toolbar). */
    fun openTab(id: Int) {
        if (b.bottomNav.menu.findItem(id) != null) b.bottomNav.selectedItemId = id else show(id)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu); return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.action_profile)?.isVisible = Session.user?.isStaff == true
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_profile) { show(R.id.nav_profile); return true }
        return super.onOptionsItemSelected(item)
    }
}
