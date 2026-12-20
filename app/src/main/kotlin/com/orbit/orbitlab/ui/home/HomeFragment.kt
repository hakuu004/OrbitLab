package com.orbit.orbitlab.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.orbit.orbitlab.R
import com.orbit.orbitlab.data.AdminRepository
import com.orbit.orbitlab.data.ModuleRepository
import com.orbit.orbitlab.data.SeedData
import com.orbit.orbitlab.databinding.FragmentHomeBinding
import com.orbit.orbitlab.model.Role
import com.orbit.orbitlab.ui.main.MainActivity
import com.orbit.orbitlab.util.currentUser
import com.orbit.orbitlab.util.styleRoleBadge
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val user = currentUser
        b.tvGreeting.text = "Halo, ${user.name}!"
        styleRoleBadge(b.tvRole, user.role)
        b.btnManage.isVisible = user.isStaff
        b.btnValidate.isVisible = user.role == Role.ADMIN

        if (user.photoUrl.isNotBlank()) {
            Glide.with(this)
                .load(user.photoUrl)
                .placeholder(R.drawable.ic_person)
                .error(R.drawable.ic_person)
                .into(b.ivHomeProfile)
        } else {
            b.ivHomeProfile.setImageResource(R.drawable.ic_person)
        }

        val main = requireActivity() as MainActivity
        b.ivHomeProfile.setOnClickListener { main.openTab(R.id.nav_profile) }
        b.btnElearning.setOnClickListener { main.openTab(R.id.nav_elearning) }
        b.btnAttendance.setOnClickListener { main.openTab(R.id.nav_attendance) }
        b.btnChat.setOnClickListener { main.openTab(R.id.nav_chat) }
        b.btnManage.setOnClickListener { main.openTab(R.id.nav_manage) }
        b.btnValidate.setOnClickListener { main.openTab(R.id.nav_profile) }

        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                val repo = ModuleRepository()
                val all = repo.getAll()
                val lan = all.firstOrNull { it.id == SeedData.LAN_ID }
                val done = repo.getChecklist(user.uid, SeedData.LAN_ID)
                var info = "Kurikulum: ${all.size} topik • ${all.count { it.hasSteps }} aktif"
                if (user.role == Role.ADMIN) {
                    info += " • ${AdminRepository().pendingUsers().size} pendaftar menunggu"
                }
                b.tvInfo.text = info
                if (lan != null) {
                    val total = lan.steps.size.coerceAtLeast(1)
                    val pct = done.size * 100 / total
                    b.tvActiveTitle.text = lan.title
                    b.progressModule.progress = pct
                    b.tvProgress.text = "Progres $pct% (${done.size}/${lan.steps.size} langkah)"
                }
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
