package com.orbit.orbitlab.ui.attendance

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.orbit.orbitlab.data.AdminRepository
import com.orbit.orbitlab.data.AttendanceRepository
import com.orbit.orbitlab.data.Base64MediaUploader
import com.orbit.orbitlab.data.MediaUploader
import com.orbit.orbitlab.databinding.FragmentAttendanceBinding
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.AttendanceSession
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.ui.adapter.MemberCheckAdapter
import com.orbit.orbitlab.ui.adapter.RankingAdapter
import com.orbit.orbitlab.ui.adapter.SessionAdapter
import com.orbit.orbitlab.util.ImageEditorDialog
import com.orbit.orbitlab.util.currentUser
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AttendanceFragment : Fragment() {
    private var _b: FragmentAttendanceBinding? = null
    private val b get() = _b!!

    private val attRepo = AttendanceRepository()
    private val adminRepo = AdminRepository()
    private val uploader: MediaUploader by lazy { Base64MediaUploader(requireContext()) }
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val rankingAdapter = RankingAdapter()
    private lateinit var sessionAdapter: SessionAdapter
    private val checked = mutableSetOf<String>()
    private var photoUri: Uri? = null
    private var editingSessionId: String? = null
    private var existingDocUrl: String = ""

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            ImageEditorDialog.show(requireContext(), uri) { editedUri ->
                photoUri = editedUri
                _b?.tvPhoto?.text = "Foto disesuaikan: ${editedUri.lastPathSegment}"
                _b?.ivPhotoPreview?.isVisible = true
                _b?.let { binding ->
                    Glide.with(this).load(editedUri).into(binding.ivPhotoPreview)
                }
            }
        }
    }

    private val isPengurus get() = currentUser.role == Role.PENGURUS

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentAttendanceBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionAdapter = SessionAdapter(
            isPengurus = isPengurus,
            onEdit = { session -> startEditSession(session) },
            onDelete = { session -> confirmDeleteSession(session) },
        )

        b.rvRanking.layoutManager = LinearLayoutManager(requireContext())
        b.rvRanking.adapter = rankingAdapter
        b.rvSessions.layoutManager = LinearLayoutManager(requireContext())
        b.rvSessions.adapter = sessionAdapter
        b.rvMembers.layoutManager = LinearLayoutManager(requireContext())

        // Hanya Pengurus yang bisa input; Anggota & Admin read-only.
        b.formCard.isVisible = isPengurus
        b.tvMode.text = if (isPengurus) "Absensi Mentoring" else "Absensi Mentoring (mode baca)"
        b.etDate.setText(dateFmt.format(Date()))
        b.etDate.setOnClickListener { pickDate() }
        b.btnPickPhoto.setOnClickListener { pickPhoto.launch("image/*") }
        b.btnSave.setOnClickListener { save() }
        load()
    }

    private fun startEditSession(session: AttendanceSession) {
        editingSessionId = session.id
        existingDocUrl = session.documentationUrl
        b.etSessionTitle.setText(session.title)
        b.etDate.setText(session.date)
        b.etNotes.setText(session.notes)
        b.btnSave.text = "Perbarui Sesi Absensi"
        b.formCard.isVisible = true
        if (session.documentationUrl.isNotBlank()) {
            b.tvPhoto.text = "Dokumentasi tersimpan"
            b.ivPhotoPreview.isVisible = true
            Glide.with(this).load(session.documentationUrl).into(b.ivPhotoPreview)
        } else {
            b.tvPhoto.text = ""
            b.ivPhotoPreview.isVisible = false
        }
        b.formCard.parent?.let { (it as? View)?.scrollTo(0, b.formCard.top) }
    }

    private fun confirmDeleteSession(session: AttendanceSession) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Sesi Absensi")
            .setMessage("Hapus sesi \"${session.title}\"? (Poin kehadiran anggota akan disesuaikan).")
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { attRepo.deleteSession(session) }
                        .onSuccess {
                            requireContext().toast("Sesi absensi dihapus.")
                            load()
                        }
                        .onFailure { requireContext().toast("Gagal menghapus: ${it.localizedMessage}") }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun pickDate() {
        val cal = Calendar.getInstance()
        DatePickerDialog(requireContext(), { _, y, m, d ->
            b.etDate.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun load() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val sessions = attRepo.getSessions()
                val users = adminRepo.approvedUsers()
                val members: List<AppUser> = users.filter { it.role == Role.ANGGOTA }
                b.rvMembers.adapter = MemberCheckAdapter(members, checked)

                sessionAdapter.submit(sessions, users.associateBy({ it.uid }, { it.name }))
                b.tvSessionEmpty.isVisible = sessions.isEmpty()

                val ranking = attRepo.ranking(sessions, users)
                rankingAdapter.submitList(ranking)
                b.tvRankEmpty.isVisible = ranking.isEmpty()
            } catch (e: Exception) {
                requireContext().toast("Gagal memuat absensi: ${e.localizedMessage}")
            }
        }
    }

    private fun save() {
        val title = b.etSessionTitle.text.toString().trim()
        val date = b.etDate.text.toString().trim()
        if (title.isEmpty() || date.isEmpty()) { requireContext().toast("Judul dan tanggal wajib diisi."); return }
        if (editingSessionId == null && checked.isEmpty()) { requireContext().toast("Centang minimal satu anggota hadir."); return }

        viewLifecycleOwner.lifecycleScope.launch {
            b.btnSave.isEnabled = false
            try {
                val newPhotoUrl = photoUri?.let { uploader.upload(it, "attendance") } ?: ""
                val finalUrl = if (newPhotoUrl.isNotBlank()) newPhotoUrl else existingDocUrl

                if (editingSessionId != null) {
                    attRepo.updateSession(editingSessionId!!, title, date, b.etNotes.text.toString().trim(), finalUrl)
                    requireContext().toast("Absensi diperbarui.")
                } else {
                    attRepo.saveSession(title, date, b.etNotes.text.toString().trim(), finalUrl,
                        checked.toList(), currentUser.uid)
                    requireContext().toast("Absensi tersimpan.")
                }

                checked.clear(); photoUri = null; editingSessionId = null; existingDocUrl = ""
                b.etSessionTitle.setText(""); b.etNotes.setText(""); b.tvPhoto.text = ""
                b.ivPhotoPreview.isVisible = false
                b.btnSave.text = "Simpan Absensi"
                load()
            } catch (e: Exception) {
                requireContext().toast("Gagal menyimpan: ${e.localizedMessage}")
            } finally {
                b.btnSave.isEnabled = true
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
