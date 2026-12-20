package com.orbit.orbitlab.ui.elearning

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.orbit.orbitlab.data.ModuleRepository
import com.orbit.orbitlab.data.SeedData
import com.orbit.orbitlab.databinding.ActivityModuleDetailBinding
import com.orbit.orbitlab.model.LearningModule
import com.orbit.orbitlab.ui.adapter.StepAdapter
import com.orbit.orbitlab.util.Session
import com.orbit.orbitlab.util.toast
import kotlinx.coroutines.launch

class ModuleDetailActivity : AppCompatActivity() {
    companion object { const val EXTRA_ID = "module_id" }

    private lateinit var b: ActivityModuleDetailBinding
    private val repo = ModuleRepository()
    private val done = mutableSetOf<Int>()
    private lateinit var module: LearningModule

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityModuleDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        b.toolbar.setNavigationOnClickListener { finish() }

        val id = intent.getStringExtra(EXTRA_ID) ?: return finish()
        val uid = Session.user?.uid ?: return finish()

        lifecycleScope.launch {
            try {
                module = repo.get(id) ?: run { toast("Modul tidak ditemukan"); finish(); return@launch }
                done.addAll(repo.getChecklist(uid, id))
                render(uid)
            } catch (e: Exception) {
                toast("Gagal memuat: ${e.localizedMessage}")
            }
        }
    }

    private fun render(uid: String) {
        b.toolbar.title = module.title
        b.tvTitle.text = module.title
        b.tvSummary.text = module.summary

        if (module.id == SeedData.LAN_ID) { b.pinSection.isVisible = true; buildPinStrip() }

        val steps = module.steps.sortedBy { it.stepNumber }
        b.tvEmptySteps.isVisible = steps.isEmpty()
        b.progressSection.isVisible = steps.isNotEmpty()
        b.rvSteps.layoutManager = LinearLayoutManager(this)
        b.rvSteps.adapter = StepAdapter(steps, done) { stepNo, checked ->
            if (checked) done.add(stepNo) else done.remove(stepNo)
            updateProgress()
            lifecycleScope.launch {
                runCatching { repo.saveChecklist(uid, module.id, done.toList()) }
                    .onFailure { toast("Checklist gagal disimpan: ${it.localizedMessage}") }
            }
        }
        updateProgress()
    }

    private fun updateProgress() {
        val total = module.steps.size.coerceAtLeast(1)
        val valid = done.count { n -> module.steps.any { it.stepNumber == n } }
        val pct = valid * 100 / total
        b.progress.progress = pct
        b.tvProgress.text = "$valid dari ${module.steps.size} langkah selesai ($pct%)"
    }

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    private fun buildPinStrip() {
        b.pinStrip.removeAllViews()
        SeedData.T568B_PINS.forEach { pin ->
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(72.dp(), ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val chip = TextView(this).apply {
                text = pin.number.toString()
                gravity = Gravity.CENTER
                textSize = 16f
                setTextColor(if (pin.number in listOf(1, 3, 5, 7)) Color.BLACK else Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = 12.dp().toFloat()
                    setColor(Color.parseColor(pin.colorHex))
                }
                layoutParams = LinearLayout.LayoutParams(48.dp(), 48.dp())
            }
            val label = TextView(this).apply { text = pin.label; textSize = 11f; gravity = Gravity.CENTER }
            col.addView(chip); col.addView(label)
            b.pinStrip.addView(col)
        }
    }
}
