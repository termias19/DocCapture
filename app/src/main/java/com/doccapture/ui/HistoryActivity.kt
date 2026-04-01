package com.doccapture.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.doccapture.R
import com.doccapture.service.CaptureSessionManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shows a list of all saved documents.
 * Tap to open, long press to share.
 */
class HistoryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val recyclerView = findViewById<RecyclerView>(R.id.documents_list)
        val emptyView = findViewById<TextView>(R.id.empty_view)

        val outputDir = CaptureSessionManager.getOutputDir(this)
        val documents = outputDir.listFiles { file ->
            file.extension.lowercase() in listOf("pdf", "docx")
        }?.sortedByDescending { it.lastModified() } ?: emptyList()

        if (documents.isEmpty()) {
            emptyView.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyView.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            recyclerView.layoutManager = LinearLayoutManager(this)
            recyclerView.adapter = DocumentAdapter(documents) { file ->
                openDocument(file)
            }
        }
    }

    private fun openDocument(file: File) {
        val uri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )

        val mimeType = when (file.extension.lowercase()) {
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

            else -> "*/*"
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        }
    }

    // ── RecyclerView Adapter ─────────────────────────────────────────────

    class DocumentAdapter(
        private val documents: List<File>,
        private val onClick: (File) -> Unit
    ) : RecyclerView.Adapter<DocumentAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val fileName: TextView = view.findViewById(R.id.doc_name)
            val fileInfo: TextView = view.findViewById(R.id.doc_info)
            val fileIcon: TextView = view.findViewById(R.id.doc_icon)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_document, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val file = documents[position]
            val dateFormat = SimpleDateFormat("MMM dd, yyyy  h:mm a", Locale.US)

            holder.fileName.text = file.nameWithoutExtension.replace("_", " ")
            holder.fileInfo.text = "${file.extension.uppercase()}  •  ${formatSize(file.length())}  •  ${dateFormat.format(Date(file.lastModified()))}"

            holder.fileIcon.text = when (file.extension.lowercase()) {
                "pdf" -> "PDF"
                "docx" -> "DOC"

                else -> "FILE"
            }

            holder.itemView.setOnClickListener { onClick(file) }
        }

        override fun getItemCount() = documents.size

        private fun formatSize(bytes: Long): String {
            return when {
                bytes < 1024 -> "$bytes B"
                bytes < 1024 * 1024 -> "${bytes / 1024} KB"
                else -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
            }
        }
    }
}
