package com.orbit.orbitlab.ui.chat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.ListenerRegistration
import com.orbit.orbitlab.data.ChatRepository
import com.orbit.orbitlab.databinding.FragmentChatBinding
import com.orbit.orbitlab.model.ChatMessage
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.ui.adapter.ChatAdapter
import com.orbit.orbitlab.util.currentUser
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch

class ChatFragment : Fragment() {
    private var _b: FragmentChatBinding? = null
    private val b get() = _b!!
    private val repo = ChatRepository()
    private var registration: ListenerRegistration? = null
    private lateinit var adapter: ChatAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentChatBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val isAdmin = currentUser.role == Role.ADMIN
        adapter = ChatAdapter(
            myUid = currentUser.uid,
            isAdmin = isAdmin,
            onDeleteClick = { msg -> confirmDeleteMessage(msg) },
        )
        b.rvChat.layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }
        b.rvChat.adapter = adapter

        b.layoutAdminHeader.isVisible = isAdmin
        if (isAdmin) {
            b.btnClearAll.setOnClickListener { confirmClearAll() }
        }

        b.btnSend.setOnClickListener {
            val text = b.etMessage.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            b.etMessage.setText("")
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { repo.send(currentUser, text) }
                    .onFailure { requireContext().toast("Pesan gagal dikirim: ${it.localizedMessage}") }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Otomatis hapus pesan > 3 hari dari Firestore saat fragment dibuka
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { repo.deleteOldMessages() }
        }
        registration = repo.listen(
            onChange = { list ->
                adapter.submitList(list) { _b?.rvChat?.scrollToPosition((list.size - 1).coerceAtLeast(0)) }
            },
            onError = { context?.toast("Chat error: ${it.localizedMessage}") },
        )
    }

    private fun confirmDeleteMessage(msg: ChatMessage) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Pesan")
            .setMessage("Hapus pesan dari \"${msg.senderName}\"?")
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { repo.deleteMessage(msg.id) }
                        .onSuccess { requireContext().toast("Pesan berhasil dihapus.") }
                        .onFailure { requireContext().toast("Gagal menghapus pesan: ${it.localizedMessage}") }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmClearAll() {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Semua Live Chat")
            .setMessage("Apakah Anda yakin ingin menghapus seluruh riwayat live chat?")
            .setPositiveButton("Hapus Semua") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { repo.clearAllMessages() }
                        .onSuccess { requireContext().toast("Semua chat berhasil dibersihkan.") }
                        .onFailure { requireContext().toast("Gagal membersihkan chat: ${it.localizedMessage}") }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onStop() { registration?.remove(); registration = null; super.onStop() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
