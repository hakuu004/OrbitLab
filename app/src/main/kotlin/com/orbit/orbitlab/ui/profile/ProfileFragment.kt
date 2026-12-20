package com.orbit.orbitlab.ui.profile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.orbit.orbitlab.R
import com.orbit.orbitlab.data.AdminRepository
import com.orbit.orbitlab.data.AuthRepository
import com.orbit.orbitlab.data.Base64MediaUploader
import com.orbit.orbitlab.databinding.FragmentProfileBinding
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.model.Status
import com.orbit.orbitlab.ui.adapter.PendingUserAdapter
import com.orbit.orbitlab.ui.auth.LoginActivity
import com.orbit.orbitlab.util.ImageEditorDialog
import com.orbit.orbitlab.util.Session
import com.orbit.orbitlab.util.currentUser
import com.orbit.orbitlab.util.statusLabel
import com.orbit.orbitlab.util.styleRoleBadge
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!
    private val adminRepo = AdminRepository()
    private val authRepo = AuthRepository()
    private val uploader by lazy { Base64MediaUploader(requireContext()) }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            ImageEditorDialog.show(requireContext(), it) { editedUri ->
                uploadPhoto(editedUri)
            }
        }
    }

    private val pendingAdapter = PendingUserAdapter(
        onApprove = { decide(it, Status.APPROVED) },
        onReject = { decide(it, Status.REJECTED) },
    )

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentProfileBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val u = currentUser
        b.tvName.text = u.name
        b.tvEmail.text = u.email
        styleRoleBadge(b.tvRole, u.role)
        b.tvStatus.text = "Status: ${statusLabel(u.status)}"

        loadPhoto(u.photoUrl)

        b.btnChangePhoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
        b.cardProfilePhoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        b.btnLogout.setOnClickListener {
            authRepo.logout(); Session.user = null
            startActivity(
                Intent(requireContext(), LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
        }

        // Panel Validasi Registrasi: hanya Admin
        b.adminPanel.isVisible = u.role == Role.ADMIN
        if (u.role == Role.ADMIN) {
            b.rvPending.layoutManager = LinearLayoutManager(requireContext())
            b.rvPending.adapter = pendingAdapter
            loadPending()
        }
    }

    private fun loadPhoto(photoUrl: String) {
        if (photoUrl.isNotBlank()) {
            Glide.with(this)
                .load(photoUrl)
                .placeholder(R.drawable.ic_person)
                .error(R.drawable.ic_person)
                .into(b.ivProfilePhoto)
        } else {
            b.ivProfilePhoto.setImageResource(R.drawable.ic_person)
        }
    }

    private fun uploadPhoto(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                requireContext().toast("Mengunggah foto profil...")
                val photoUrl = uploader.upload(uri, "profile_photos")
                val u = currentUser
                authRepo.updatePhotoUrl(u.uid, photoUrl)
                Session.user = u.copy(photoUrl = photoUrl)
                loadPhoto(photoUrl)
                requireContext().toast("Foto profil berhasil diperbarui.")
            } catch (e: Exception) {
                requireContext().toast("Gagal memperbarui foto profil: ${e.localizedMessage}")
            }
        }
    }

    private fun loadPending() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val list = adminRepo.pendingUsers()
                pendingAdapter.submitList(list)
                b.tvPendingEmpty.isVisible = list.isEmpty()
            } catch (e: Exception) {
                requireContext().toast("Gagal memuat pendaftar: ${e.localizedMessage}")
            }
        }
    }

    private fun decide(user: AppUser, status: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                adminRepo.setStatus(user.uid, status)
                requireContext().toast(if (status == Status.APPROVED) "${user.name} disetujui" else "${user.name} ditolak")
                loadPending()
            } catch (e: Exception) {
                requireContext().toast("Gagal: ${e.localizedMessage}")
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
