package com.orbit.orbitlab.ui.manage

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.orbit.orbitlab.data.Base64MediaUploader
import com.orbit.orbitlab.data.MediaUploader
import com.orbit.orbitlab.data.ModuleRepository
import com.orbit.orbitlab.data.SeedData
import com.orbit.orbitlab.databinding.FragmentManageBinding
import com.orbit.orbitlab.databinding.ItemStepEditorBinding
import com.orbit.orbitlab.model.LearningModule
import com.orbit.orbitlab.model.ModuleStep
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch

import com.orbit.orbitlab.util.ImageEditorDialog

/** Portal Kelola (Pengurus & Admin): tambah/edit modul + langkah praktikum dinamis. */
class ManageFragment : Fragment() {
    private var _b: FragmentManageBinding? = null
    private val b get() = _b!!

    private val repo = ModuleRepository()
    private val uploader: MediaUploader by lazy { Base64MediaUploader(requireContext()) }
    private var loaded: LearningModule? = null
    private var pendingRow: ItemStepEditorBinding? = null

    private val customIndex get() = SeedData.CATALOG.size   // posisi spinner "Modul tambahan"

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val row = pendingRow ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        ImageEditorDialog.show(requireContext(), uri) { editedUri ->
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val url = uploader.upload(editedUri, "modules")
                    row.tvAttachment.tag = url
                    row.tvAttachment.text = "Lampiran: ${url.substringAfterLast('/')}"
                } catch (e: Exception) {
                    requireContext().toast("Upload gagal: ${e.localizedMessage}")
                }
            }
        }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentManageBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val options = SeedData.CATALOG.mapIndexed { i, c -> "${i + 1}. ${c.title}" } + "+ Modul tambahan (baru)"
        b.spTopic.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, options)
        b.spTopic.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = loadTopic(pos)
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        b.btnAddStep.setOnClickListener { addRow(null) }
        b.btnPublish.setOnClickListener { publish() }
    }

    private fun loadTopic(pos: Int) {
        b.stepsContainer.removeAllViews()
        if (pos == customIndex) {
            loaded = null; b.etTitle.setText(""); b.etSummary.setText(""); return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val m = runCatching { repo.get(SeedData.moduleId(pos + 1)) }.getOrNull()
            loaded = m
            b.etTitle.setText(m?.title ?: SeedData.CATALOG[pos].title)
            b.etSummary.setText(m?.summary ?: SeedData.CATALOG[pos].summary)
            b.stepsContainer.removeAllViews()
            m?.steps?.sortedBy { it.stepNumber }?.forEach { addRow(it) }
        }
    }

    private fun addRow(step: ModuleStep?) {
        val row = ItemStepEditorBinding.inflate(layoutInflater, b.stepsContainer, false)
        step?.let {
            row.etStepTitle.setText(it.title)
            row.etStepDesc.setText(it.description)
            row.etStepNote.setText(it.note)
            row.tvAttachment.tag = it.imageUrl
            if (it.imageUrl.isNotBlank()) row.tvAttachment.text = "Lampiran: ${it.imageUrl.substringAfterLast('/')}"
        }
        row.btnAttach.setOnClickListener { pendingRow = row; pickImage.launch("image/*") }
        row.btnDelete.setOnClickListener { b.stepsContainer.removeView(row.root); renumber() }
        row.btnUp.setOnClickListener {
            val i = b.stepsContainer.indexOfChild(row.root)
            if (i > 0) { b.stepsContainer.removeViewAt(i); b.stepsContainer.addView(row.root, i - 1); renumber() }
        }
        row.btnDown.setOnClickListener {
            val i = b.stepsContainer.indexOfChild(row.root)
            if (i < b.stepsContainer.childCount - 1) {
                b.stepsContainer.removeViewAt(i); b.stepsContainer.addView(row.root, i + 1); renumber()
            }
        }
        b.stepsContainer.addView(row.root)
        renumber()
    }

    private fun renumber() {
        for (i in 0 until b.stepsContainer.childCount) {
            ItemStepEditorBinding.bind(b.stepsContainer.getChildAt(i)).tvStepLabel.text = "Langkah ${i + 1}"
        }
    }

    private fun collectSteps(): List<ModuleStep>? {
        val steps = mutableListOf<ModuleStep>()
        for (i in 0 until b.stepsContainer.childCount) {
            val r = ItemStepEditorBinding.bind(b.stepsContainer.getChildAt(i))
            val title = r.etStepTitle.text.toString().trim()
            if (title.isEmpty()) { requireContext().toast("Judul langkah ${i + 1} belum diisi."); return null }
            steps += ModuleStep(
                stepNumber = i + 1, title = title,
                description = r.etStepDesc.text.toString().trim(),
                imageUrl = (r.tvAttachment.tag as? String).orEmpty(),
                note = r.etStepNote.text.toString().trim()
            )
        }
        return steps
    }

    private fun publish() {
        val title = b.etTitle.text.toString().trim()
        if (title.isEmpty()) { requireContext().toast("Judul modul wajib diisi."); return }
        val steps = collectSteps() ?: return
        val pos = b.spTopic.selectedItemPosition

        viewLifecycleOwner.lifecycleScope.launch {
            b.progress.isVisible = true; b.btnPublish.isEnabled = false
            try {
                val isCustom = pos == customIndex
                val order = if (isCustom)
                    (repo.getAll().maxOfOrNull { it.order } ?: SeedData.CATALOG.size).coerceAtLeast(SeedData.CATALOG.size) + 1
                else pos + 1
                val module = LearningModule(
                    id = if (isCustom) "modul_custom_${System.currentTimeMillis()}" else SeedData.moduleId(order),
                    title = title,
                    category = loaded?.category
                        ?: if (!isCustom) SeedData.CATALOG[pos].category
                        else if (steps.isNotEmpty()) "praktikum" else "teori",
                    order = order,
                    summary = b.etSummary.text.toString().trim(),
                    isInitialSeed = loaded?.isInitialSeed ?: false,
                    steps = steps
                )
                repo.save(module)
                requireContext().toast("Modul dipublikasikan.")
                if (isCustom) { b.etTitle.setText(""); b.etSummary.setText(""); b.stepsContainer.removeAllViews() }
                else loaded = module
            } catch (e: Exception) {
                requireContext().toast("Gagal publish: ${e.localizedMessage}")
            } finally {
                b.progress.isVisible = false; b.btnPublish.isEnabled = true
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
