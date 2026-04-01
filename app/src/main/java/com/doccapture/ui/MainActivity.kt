package com.doccapture.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.AdapterView
import android.widget.TextView
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.doccapture.R
import com.doccapture.service.CaptureSessionManager

/**
 * Simple settings screen.
 * 
 * - Format dropdown (PDF / DOCX / PPTX)
 * - Shows output folder path
 * - View documents button
 * - Handles permissions on first launch
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        requestPermissions()
        setupFormatDropdown()
        showOutputPath()
        setupDocumentsButton()
    }

    override fun onResume() {
        super.onResume()
        updateDocCount()
    }

    private fun setupDocumentsButton() {
        findViewById<Button>(R.id.btn_view_documents).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
    }

    private fun updateDocCount() {
        val outputDir = CaptureSessionManager.getOutputDir(this)
        val count = outputDir.listFiles { file ->
            file.extension.lowercase() in listOf("pdf", "docx")
        }?.size ?: 0

        val countView = findViewById<TextView>(R.id.doc_count)
        countView.text = when (count) {
            0 -> "No documents yet"
            1 -> "1 document saved"
            else -> "$count documents saved"
        }
    }

    private fun setupFormatDropdown() {
        val spinner = findViewById<Spinner>(R.id.format_spinner)
        val formats = arrayOf("PDF", "DOCX")

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, formats)
        spinner.adapter = adapter

        // Load saved preference
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val savedFormat = prefs.getString("output_format", "PDF") ?: "PDF"
        spinner.setSelection(formats.indexOf(savedFormat))

        // Save on change
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                prefs.edit().putString("output_format", formats[pos]).apply()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun showOutputPath() {
        val pathView = findViewById<TextView>(R.id.output_path)
        val outputDir = CaptureSessionManager.getOutputDir(this)
        pathView.text = "Documents saved to:\n${outputDir.absolutePath}"
    }

    private fun requestPermissions() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            // Android 11-12
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissions.toTypedArray(),
                PERMISSION_REQUEST_CODE
            )
        }
    }
}
