package com.orbit.orbitlab.ui.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.orbit.orbitlab.R
import com.orbit.orbitlab.databinding.ItemChatBinding
import com.orbit.orbitlab.databinding.ItemMemberCheckBinding
import com.orbit.orbitlab.databinding.ItemModuleBinding
import com.orbit.orbitlab.databinding.ItemPendingUserBinding
import com.orbit.orbitlab.databinding.ItemRankingBinding
import com.orbit.orbitlab.databinding.ItemSessionBinding
import com.orbit.orbitlab.databinding.ItemStepBinding
import com.orbit.orbitlab.model.AppUser
import com.orbit.orbitlab.model.AttendanceSession
import com.orbit.orbitlab.model.ChatMessage
import com.orbit.orbitlab.model.LearningModule
import com.orbit.orbitlab.model.ModuleStep
import com.orbit.orbitlab.model.RankItem
import com.orbit.orbitlab.util.roleLabel
import com.orbit.orbitlab.util.styleRoleBadge
import java.text.SimpleDateFormat
import java.util.Locale

class ModuleAdapter(private val onClick: (LearningModule) -> Unit) :
    ListAdapter<LearningModule, ModuleAdapter.VH>(object : DiffUtil.ItemCallback<LearningModule>() {
        override fun areItemsTheSame(a: LearningModule, b: LearningModule) = a.id == b.id
        override fun areContentsTheSame(a: LearningModule, b: LearningModule) = a == b
    }) {
    class VH(val b: ItemModuleBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemModuleBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val m = getItem(pos)
        with(h.b) {
            tvOrder.text = m.order.toString()
            tvTitle.text = m.title
            tvSummary.text = m.summary
            val active = m.hasSteps
            tvStatus.text = if (active) "Aktif" else "Penyusunan"
            tvStatus.backgroundTintList =
                ColorStateList.valueOf(Color.parseColor(if (active) "#16A34A" else "#CA8A04"))
            root.setOnClickListener { onClick(m) }
        }
    }
}

class StepAdapter(
    private val steps: List<ModuleStep>,
    private val done: Set<Int>,
    private val onToggle: (stepNumber: Int, checked: Boolean) -> Unit
) : RecyclerView.Adapter<StepAdapter.VH>() {
    class VH(val b: ItemStepBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemStepBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = steps.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val s = steps[pos]
        with(h.b) {
            tvStepTitle.text = "${s.stepNumber}. ${s.title}"
            tvDesc.text = s.description
            tvNote.isVisible = s.note.isNotBlank()
            tvNote.text = "Catatan: ${s.note}"
            ivImage.isVisible = s.imageUrl.isNotBlank()
            if (s.imageUrl.isNotBlank()) Glide.with(ivImage).load(s.imageUrl).into(ivImage)
            cbDone.setOnCheckedChangeListener(null)
            cbDone.isChecked = s.stepNumber in done
            cbDone.setOnCheckedChangeListener { _, c -> onToggle(s.stepNumber, c) }
        }
    }
}

class MemberCheckAdapter(
    private val members: List<AppUser>,
    private val checked: MutableSet<String>
) : RecyclerView.Adapter<MemberCheckAdapter.VH>() {
    class VH(val b: ItemMemberCheckBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemMemberCheckBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = members.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val u = members[pos]
        with(h.b.cbMember) {
            setOnCheckedChangeListener(null)
            text = u.name
            isChecked = u.uid in checked
            setOnCheckedChangeListener { _, c -> if (c) checked.add(u.uid) else checked.remove(u.uid) }
        }
    }
}

class RankingAdapter : ListAdapter<RankItem, RankingAdapter.VH>(object : DiffUtil.ItemCallback<RankItem>() {
    override fun areItemsTheSame(a: RankItem, b: RankItem) = a.uid == b.uid
    override fun areContentsTheSame(a: RankItem, b: RankItem) = a == b
}) {
    class VH(val b: ItemRankingBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemRankingBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = getItem(pos)
        h.b.tvRank.text = "${pos + 1}."
        h.b.tvName.text = r.name
        h.b.tvCount.text = "${r.count}/${r.totalSessions} hadir"
    }
}

class SessionAdapter(
    private val isPengurus: Boolean,
    private val onEdit: (AttendanceSession) -> Unit,
    private val onDelete: (AttendanceSession) -> Unit,
) : RecyclerView.Adapter<SessionAdapter.VH>() {
    class VH(val b: ItemSessionBinding) : RecyclerView.ViewHolder(b.root)

    private var items: List<AttendanceSession> = emptyList()
    private var names: Map<String, String> = emptyMap()

    fun submit(list: List<AttendanceSession>, nameByUid: Map<String, String>) {
        items = list; names = nameByUid; notifyDataSetChanged()
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemSessionBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val s = items[pos]
        with(h.b) {
            tvTitle.text = s.title
            tvDate.text = s.date
            tvPresent.text = "Hadir (${s.presentUids.size}): " +
                s.presentUids.joinToString { names[it] ?: "?" }.ifBlank { "-" }
            tvNotes.isVisible = s.notes.isNotBlank()
            tvNotes.text = s.notes
            ivDoc.isVisible = s.documentationUrl.isNotBlank()
            if (s.documentationUrl.isNotBlank()) Glide.with(ivDoc).load(s.documentationUrl).into(ivDoc)

            layoutActions.isVisible = isPengurus
            btnEditSession.setOnClickListener { onEdit(s) }
            btnDeleteSession.setOnClickListener { onDelete(s) }
        }
    }
}

class ChatAdapter(
    private val myUid: String,
    private val isAdmin: Boolean = false,
    private val onDeleteClick: ((ChatMessage) -> Unit)? = null,
) : ListAdapter<ChatMessage, ChatAdapter.VH>(object : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(a: ChatMessage, b: ChatMessage) = a.id == b.id
        override fun areContentsTheSame(a: ChatMessage, b: ChatMessage) = a == b
    }) {
    class VH(val b: ItemChatBinding) : RecyclerView.ViewHolder(b.root)

    private val timeFmt = SimpleDateFormat("HH:mm", Locale("id", "ID"))

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemChatBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val m = getItem(pos)
        with(h.b) {
            tvSender.text = m.senderName
            styleRoleBadge(tvRoleBadge, m.senderRole)
            tvRoleBadge.text = roleLabel(m.senderRole)
            tvMessage.text = m.message
            tvTime.text = m.createdAt?.toDate()?.let { timeFmt.format(it) } ?: ""

            val isMine = m.senderUid == myUid
            layoutChatRow.gravity = if (isMine) Gravity.END else Gravity.START

            val activeAvatar = if (isMine) ivAvatarRight else ivAvatarLeft
            val inactiveAvatar = if (isMine) ivAvatarLeft else ivAvatarRight

            inactiveAvatar.isVisible = false
            activeAvatar.isVisible = true

            if (m.senderPhotoUrl.isNotBlank()) {
                Glide.with(activeAvatar)
                    .load(m.senderPhotoUrl)
                    .placeholder(R.drawable.ic_person)
                    .error(R.drawable.ic_person)
                    .into(activeAvatar)
            } else {
                activeAvatar.setImageResource(R.drawable.ic_person)
            }

            if (isAdmin && (onDeleteClick != null)) {
                bubble.setOnLongClickListener {
                    onDeleteClick.invoke(m)
                    true
                }
            } else {
                bubble.setOnLongClickListener(null)
            }
        }
    }
}

class PendingUserAdapter(
    private val onApprove: (AppUser) -> Unit,
    private val onReject: (AppUser) -> Unit
) : ListAdapter<AppUser, PendingUserAdapter.VH>(object : DiffUtil.ItemCallback<AppUser>() {
    override fun areItemsTheSame(a: AppUser, b: AppUser) = a.uid == b.uid
    override fun areContentsTheSame(a: AppUser, b: AppUser) = a == b
}) {
    class VH(val b: ItemPendingUserBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemPendingUserBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val u = getItem(pos)
        h.b.tvName.text = "${u.name} • ${roleLabel(u.role)}"
        h.b.tvDetail.text = "${u.email} • Menunggu"
        h.b.btnApprove.setOnClickListener { onApprove(u) }
        h.b.btnReject.setOnClickListener { onReject(u) }
    }
}
