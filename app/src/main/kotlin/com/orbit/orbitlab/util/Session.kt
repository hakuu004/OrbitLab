package com.orbit.orbitlab.util

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.model.Status

/** Pengguna aktif (diisi MainActivity setelah status `approved` terverifikasi). */
object Session {
    var user: AppUser? = null
}

val Fragment.currentUser: AppUser get() = Session.user!!

fun Context.toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

fun roleLabel(role: String) = when (role) {
    Role.ADMIN -> "Admin"
    Role.PENGURUS -> "Pengurus"
    else -> "Anggota"
}

fun statusLabel(status: String) = when (status) {
    Status.APPROVED -> "Aktif & Tervalidasi"
    Status.REJECTED -> "Ditolak"
    else -> "Menunggu Validasi"
}

fun styleRoleBadge(tv: TextView, role: String) {
    tv.text = roleLabel(role)
    val hex = when (role) {
        Role.ADMIN -> "#7C3AED"
        Role.PENGURUS -> "#0891B2"
        else -> "#475569"
    }
    tv.backgroundTintList = ColorStateList.valueOf(Color.parseColor(hex))
}
