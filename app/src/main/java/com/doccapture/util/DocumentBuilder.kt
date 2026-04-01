package com.doccapture.util

import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Image
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.properties.TextAlignment
import org.apache.poi.util.Units
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DocumentBuilder {

    enum class OutputFormat { PDF, DOCX }

    fun build(
        results: List<OcrEngine.OcrResult>,
        outputDir: File,
        fileName: String,
        format: OutputFormat
    ): File {
        return when (format) {
            OutputFormat.PDF -> buildPdf(results, outputDir, fileName)
            OutputFormat.DOCX -> buildDocx(results, outputDir, fileName)
        }
    }

    private fun buildPdf(
        results: List<OcrEngine.OcrResult>,
        outputDir: File,
        fileName: String
    ): File {
        val outputFile = File(outputDir, "$fileName.pdf")
        val writer = PdfWriter(FileOutputStream(outputFile))
        val pdfDoc = PdfDocument(writer)
        val document = Document(pdfDoc, PageSize.A4)

        for (result in results) {
            try {
                val imageData = ImageDataFactory.create(result.photoFile.absolutePath)
                val image = Image(imageData).apply {
                    setMaxWidth(pdfDoc.defaultPageSize.width - 72f)
                    setAutoScale(true)
                }
                document.add(image)
            } catch (e: Exception) {
                document.add(Paragraph("[Photo could not be embedded]"))
            }

            document.add(Paragraph("─".repeat(60))
                .setTextAlignment(TextAlignment.CENTER)
                .setFontSize(8f))
            val cleanText = TextCleaner.clean(result.extractedText)

            if (cleanText.isNotBlank()) {
                document.add(
                    Paragraph(cleanText)
                        .setFontSize(11f)
                        .setTextAlignment(TextAlignment.LEFT)
                )
            } else {
                document.add(
                    Paragraph("[No text detected in this image]")
                        .setFontSize(10f)
                        .setItalic()
                )
            }

            if (result != results.last()) {
                document.add(com.itextpdf.layout.element.AreaBreak())
            }
        }

        document.close()
        return outputFile
    }

    private fun buildDocx(
        results: List<OcrEngine.OcrResult>,
        outputDir: File,
        fileName: String
    ): File {
        val outputFile = File(outputDir, "$fileName.docx")
        val document = XWPFDocument()

        for ((index, result) in results.withIndex()) {
            try {
                val imgStream = FileInputStream(result.photoFile)
                val imgType = when (result.photoFile.extension.lowercase()) {
                    "png" -> XWPFDocument.PICTURE_TYPE_PNG
                    else -> XWPFDocument.PICTURE_TYPE_JPEG
                }
                val run = document.createParagraph().createRun()
                run.addPicture(
                    imgStream,
                    imgType,
                    result.photoFile.name,
                    Units.toEMU(400.0),
                    Units.toEMU(300.0)
                )
                imgStream.close()
            } catch (e: Exception) {
                val run = document.createParagraph().createRun()
                run.setText("[Photo could not be embedded]")
            }

            val sepParagraph = document.createParagraph()
            val sepRun = sepParagraph.createRun()
            sepRun.setText("─".repeat(50))
            sepRun.fontSize = 8

            val textParagraph = document.createParagraph()
            val textRun = textParagraph.createRun()

            val cleanText = TextCleaner.clean(result.extractedText)

            if (cleanText.isNotBlank()) {
                val lines = cleanText.split("\n")
                for ((lineIdx, line) in lines.withIndex()) {
                    textRun.setText(line)
                    if (lineIdx < lines.size - 1) {
                        textRun.addBreak()
                    }
                }
            } else {
                textRun.isItalic = true
                textRun.setText("[No text detected in this image]")
            }

            if (index < results.size - 1) {
                val breakParagraph = document.createParagraph()
                breakParagraph.isPageBreak = true
            }
        }

        FileOutputStream(outputFile).use { document.write(it) }
        document.close()
        return outputFile
    }
}