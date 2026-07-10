package com.stunting.app.ui.result

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.stunting.app.R
import com.stunting.app.data.repository.MeasurementRepository
import com.stunting.app.databinding.FragmentResultBinding
import com.stunting.app.domain.model.MeasurementResult
import dagger.hilt.android.AndroidEntryPoint
import java.io.OutputStreamWriter
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ResultFragment : Fragment() {

    @Inject
    lateinit var repository: MeasurementRepository

    private var _binding: FragmentResultBinding? = null
    private val binding get() = _binding!!

    private var displayedGroups: List<ChildMeasurementGroup> = emptyList()

    private val createCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) exportCsv(uri)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupButtons()
        observeResults()
    }

    private fun observeResults() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.getAllMeasurements().collect { results ->
                    displayedGroups = buildGroups(results)
                    showTable(displayedGroups)
                }
            }
        }
    }

    private fun buildGroups(results: List<MeasurementResult>): List<ChildMeasurementGroup> {
        return results
            .sortedBy { it.timestamp }
            .chunked(TAKES_PER_CHILD)
            .filter { it.size == TAKES_PER_CHILD }
            .mapIndexed { index, takes ->
                ChildMeasurementGroup(
                    childNo = index + 1,
                    child = takes.first().child,
                    takes = takes
                )
            }
    }

    private fun showTable(groups: List<ChildMeasurementGroup>) {
        binding.tableResults.removeAllViews()
        binding.tvTotalData.text = "Total anak: ${groups.size}"
        binding.tvEmptyState.visibility = if (groups.isEmpty()) View.VISIBLE else View.GONE
        binding.tableResults.visibility = if (groups.isEmpty()) View.GONE else View.VISIBLE

        if (groups.isEmpty()) return

        val header = TableRow(requireContext())
        val headerColor = ContextCompat.getColor(requireContext(), R.color.primary)
        header.setBackgroundColor(headerColor)

        listOf("Anak", "Gender", "Umur", "Rata-rata", "Z-Score", "Status", "Detail").forEach {
            header.addView(createCell(it, true, headerColor))
        }

        binding.tableResults.addView(header)

        groups.forEachIndexed { index, group ->
            val row = TableRow(requireContext())
            val rowColor = if (index % 2 == 0) {
                ContextCompat.getColor(requireContext(), R.color.surface)
            } else {
                ContextCompat.getColor(requireContext(), R.color.surface_variant)
            }

            row.addView(createCell("Anak ${group.childNo}", false, rowColor))
            row.addView(createCell(group.child.gender.displayName(), false, rowColor))
            row.addView(createCell("${group.child.ageMonths} bln", false, rowColor))
            row.addView(createCell("%.1f cm".format(group.averageHeightCm), false, rowColor))
            row.addView(createCell("%.2f".format(group.zScore), false, rowColor))
            row.addView(createCell(group.status.displayName(), false, rowColor))

            val detailCell = createCell("Detail", false, rowColor).apply {
                setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
                setTypeface(null, Typeface.BOLD)
                setOnClickListener { showDetailDialog(group) }
            }
            row.addView(detailCell)

            binding.tableResults.addView(row)
        }
    }

    private fun showDetailDialog(group: ChildMeasurementGroup) {
        val detail = buildString {
            appendLine("Detail Anak ${group.childNo}")
            appendLine("Umur: ${group.child.ageMonths} bulan")
            appendLine()
            group.takes.forEachIndexed { index, result ->
                appendLine("Take ${index + 1}: %.1f cm".format(result.estimatedHeightCm))
            }
            appendLine()
            appendLine("Rata-rata: %.1f cm".format(group.averageHeightCm))
            appendLine("Z-score: %.2f".format(group.zScore))
            appendLine("Status: ${group.status.displayName()}")
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Detail 4x Take")
            .setMessage(detail)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun createCell(text: String, isHeader: Boolean, backgroundColor: Int): TextView {
        return TextView(requireContext()).apply {
            this.text = text
            gravity = Gravity.CENTER_VERTICAL
            minHeight = 44.dp
            setPadding(14.dp, 12.dp, 14.dp, 12.dp)
            textSize = if (isHeader) 14f else 13f
            setTextColor(
                if (isHeader) {
                    Color.WHITE
                } else {
                    ContextCompat.getColor(requireContext(), R.color.text_primary)
                }
            )
            setBackgroundColor(backgroundColor)
            if (isHeader) setTypeface(null, Typeface.BOLD)
        }
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).toInt()

    private fun setupButtons() {
        binding.btnNewMeasurement.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnExportCsv.setOnClickListener {
            if (displayedGroups.isEmpty()) {
                Toast.makeText(requireContext(), "Belum ada data untuk diexport", Toast.LENGTH_SHORT).show()
            } else {
                createCsvLauncher.launch("hasil_pengukuran_stunting.csv")
            }
        }

        binding.btnClearData.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                MeasurementStore.clear()
                repository.deleteAllMeasurements()
                Toast.makeText(requireContext(), "Semua data dihapus", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportCsv(uri: Uri) {
        try {
            requireContext().contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    writer.appendLine("Anak,Gender,Umur Bulan,Take 1,Take 2,Take 3,Take 4,Rata-rata,Z-Score,Status")

                    displayedGroups.forEach { group ->
                        val takes = group.takes.map { "%.1f".format(it.estimatedHeightCm) }

                        writer.appendLine(
                            listOf(
                                "Anak ${group.childNo}",
                                group.child.gender.displayName(),
                                group.child.ageMonths.toString(),
                                takes.getOrNull(0) ?: "",
                                takes.getOrNull(1) ?: "",
                                takes.getOrNull(2) ?: "",
                                takes.getOrNull(3) ?: "",
                                "%.1f".format(group.averageHeightCm),
                                "%.2f".format(group.zScore),
                                group.status.displayName()
                            ).joinToString(",") { csvEscape(it) }
                        )
                    }
                }
            }

            Toast.makeText(requireContext(), "CSV berhasil diexport", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Gagal export CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val TAKES_PER_CHILD = 4
    }
}
