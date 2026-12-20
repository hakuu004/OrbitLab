package com.orbit.orbitlab.ui.elearning

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayoutMediator
import com.orbit.orbitlab.databinding.FragmentElearningBinding

class ELearningFragment : Fragment() {
    private var _b: FragmentElearningBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentElearningBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.pager.adapter = object : FragmentStateAdapter(childFragmentManager, viewLifecycleOwner.lifecycle) {
            override fun getItemCount() = 2
            override fun createFragment(position: Int) =
                ModuleListFragment.newInstance(if (position == 0) ModuleListFragment.MODE_MATERI else ModuleListFragment.MODE_PRAKTIKUM)
        }
        TabLayoutMediator(b.tabs, b.pager) { tab, pos -> tab.text = if (pos == 0) "Materi" else "Praktikum" }.attach()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
