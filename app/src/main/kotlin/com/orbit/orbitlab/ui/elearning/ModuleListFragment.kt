package com.orbit.orbitlab.ui.elearning

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.orbit.orbitlab.data.ModuleRepository
import com.orbit.orbitlab.databinding.FragmentModuleListBinding
import com.orbit.orbitlab.ui.adapter.ModuleAdapter
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch

class ModuleListFragment : Fragment() {
    companion object {
        const val MODE_MATERI = "materi"
        const val MODE_PRAKTIKUM = "praktikum"
        fun newInstance(mode: String) = ModuleListFragment().apply {
            arguments = Bundle().apply { putString("mode", mode) }
        }
    }

    private var _b: FragmentModuleListBinding? = null
    private val b get() = _b!!
    private val repo = ModuleRepository()
    private val mode get() = requireArguments().getString("mode", MODE_MATERI)

    private val adapter = ModuleAdapter { m ->
        startActivity(Intent(requireContext(), ModuleDetailActivity::class.java)
            .putExtra(ModuleDetailActivity.EXTRA_ID, m.id))
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentModuleListBinding.inflate(i, c, false)
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter
        return b.root
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                var list = repo.getAll()
                // Tab Praktikum: modul praktikum atau yang sudah punya langkah kerja
                if (mode == MODE_PRAKTIKUM) list = list.filter { it.category == "praktikum" || it.hasSteps }
                adapter.submitList(list)
                b.tvEmpty.isVisible = list.isEmpty()
            } catch (e: Exception) {
                requireContext().toast("Gagal memuat modul: ${e.localizedMessage}")
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
