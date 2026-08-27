package com.globaljvp.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.globaljvp.data.model.Ticket
import com.globaljvp.data.model.UserModel
import com.itextpdf.text.Document
import com.itextpdf.text.Paragraph
import com.itextpdf.text.Phrase
import com.itextpdf.text.pdf.PdfPCell
import com.itextpdf.text.pdf.PdfPTable
import com.itextpdf.text.pdf.PdfWriter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object PdfHelper {

    fun generateAndShareReport(context: Context, users: List<Any>, tickets: List<Any>) {
        try {
            val typedUsers = users.filterIsInstance<UserModel>()
            val typedTickets = tickets.filterIsInstance<Ticket>()

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "GlobalJVP_System_Report_$timeStamp.pdf"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

            val document = Document()
            PdfWriter.getInstance(document, FileOutputStream(file))
            document.open()

            document.add(Paragraph("GlobalJVP System Report\n\n"))
            document.add(Paragraph("Date: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()) + "\n\n"))

            document.add(Paragraph("=== Resolved Tickets & Status ==="))
            val resolved = typedTickets.filter { it.status == "Resolved" || it.status == "Closed" }
            document.add(Paragraph("Total Resolved/Closed Tickets: ${resolved.size}\n\n"))

            if (resolved.isNotEmpty()) {
                val table = PdfPTable(4)
                table.widthPercentage = 100f
                table.addCell(PdfPCell(Phrase("ID")))
                table.addCell(PdfPCell(Phrase("Title")))
                table.addCell(PdfPCell(Phrase("Priority")))
                table.addCell(PdfPCell(Phrase("Category")))

                for (t in resolved) {
                    table.addCell(t.id)
                    table.addCell(t.subject)
                    table.addCell(t.priority)
                    table.addCell(t.category)
                }
                document.add(table)
            } else {
                document.add(Paragraph("No resolved tickets found.\n"))
            }

            document.add(Paragraph("\n\n=== Corporate Users Overview ==="))
            document.add(Paragraph("Total Registered Corporate Users: ${typedUsers.size}\n\n"))
            
            val userTable = PdfPTable(3)
            userTable.widthPercentage = 100f
            userTable.addCell(PdfPCell(Phrase("Name")))
            userTable.addCell(PdfPCell(Phrase("Email")))
            userTable.addCell(PdfPCell(Phrase("Company")))

            for (u in typedUsers.take(50)) { // Limit to 50 for quick report
                userTable.addCell(u.name)
                userTable.addCell(u.email)
                userTable.addCell(u.company)
            }
            document.add(userTable)

            document.close()

            sharePdf(context, file)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error generating PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun generateTicketReport(context: Context, comp: String, dateF: String, statF: String, prioF: String, tickets: List<Any>) {
        try {
            val typedTickets = tickets.filterIsInstance<Ticket>()

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "GlobalJVP_Tickets_$timeStamp.pdf"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

            val document = Document()
            PdfWriter.getInstance(document, FileOutputStream(file))
            document.open()

            document.add(Paragraph("GlobalJVP Enterprise Ticket Report\n\n"))
            document.add(Paragraph("Client: $comp | Time: $dateF | Status: $statF | Priority: $prioF\n\n"))

            val table = PdfPTable(4)
            table.widthPercentage = 100f
            table.addCell("ID")
            table.addCell("Title")
            table.addCell("Status")
            table.addCell("Priority")

            for (t in typedTickets) {
                table.addCell(t.id)
                table.addCell(t.subject)
                table.addCell(t.status)
                table.addCell(t.priority)
            }
            document.add(table)
            document.close()

            sharePdf(context, file)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error generating Ticket PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun generateVisitReport(context: Context, visits: List<com.globaljvp.data.model.ClientVisit>) {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "GlobalJVP_Visit_History_$timeStamp.pdf"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

            val document = Document()
            PdfWriter.getInstance(document, FileOutputStream(file))
            document.open()

            document.add(Paragraph("GlobalJVP Client Visit Report\n\n"))
            document.add(Paragraph("Generated on: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()) + "\n\n"))

            val table = PdfPTable(4)
            table.widthPercentage = 100f
            table.addCell("Date")
            table.addCell("Company / Client")
            table.addCell("Technician")
            table.addCell("Duration")

            for (v in visits) {
                table.addCell(v.date)
                table.addCell(v.company)
                table.addCell(v.technician)
                table.addCell(v.duration)
            }
            document.add(table)
            document.close()

            sharePdf(context, file)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error generating Visit PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun generateSingleTicketReport(context: Context, ticket: Ticket) {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "GlobalJVP_Incident_${ticket.id}_$timeStamp.pdf"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

            val document = Document()
            PdfWriter.getInstance(document, FileOutputStream(file))
            document.open()

            document.add(Paragraph("GlobalJVP Incident Report: ${ticket.id}\n"))
            document.add(Paragraph("Generated on: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()) + "\n\n"))

            document.add(Paragraph("=== Subject ==="))
            document.add(Paragraph("${ticket.subject}\n\n"))
            
            document.add(Paragraph("=== Details ==="))
            document.add(Paragraph("Status: ${ticket.status}"))
            document.add(Paragraph("Priority: ${ticket.priority}"))
            document.add(Paragraph("Category: ${ticket.category}"))
            document.add(Paragraph("Type: ${ticket.requestType}\n\n"))
            
            document.add(Paragraph("=== Requester Info ==="))
            document.add(Paragraph("Name: ${ticket.name}"))
            document.add(Paragraph("Company: ${ticket.company}"))
            document.add(Paragraph("Email: ${ticket.email}"))
            document.add(Paragraph("Phone: ${ticket.phone}\n\n"))
            
            document.add(Paragraph("=== Asset Info ==="))
            document.add(Paragraph("Asset Tag: ${ticket.asset}"))
            document.add(Paragraph("Device: ${ticket.device}"))
            document.add(Paragraph("Remote Support Approved: ${ticket.remoteSupport}\n\n"))

            if (ticket.description.isNotBlank()) {
                document.add(Paragraph("=== Description ==="))
                document.add(Paragraph("${ticket.description}\n\n"))
            }
            
            if (ticket.resolveDescription.isNotBlank()) {
                document.add(Paragraph("=== Resolution Notes ==="))
                document.add(Paragraph("${ticket.resolveDescription}\n\n"))
            }

            document.close()
            sharePdf(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error generating Incident PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun generateAssetConfigReport(
        context: Context,
        clientName: String,
        deviceModel: String,
        assetTag: String,
        checkpoints: List<Pair<String, String>>,
        remarks: String,
        peripherals: List<Pair<String, String>> = emptyList()
    ) {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "System_Config_${assetTag}_$timeStamp.pdf"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

            val document = Document(com.itextpdf.text.PageSize.A4, 36f, 36f, 36f, 36f)
            val writer = PdfWriter.getInstance(document, FileOutputStream(file))
            document.open()

            // Enterprise Branding Fonts
            val mainTitleFont = com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 20f, com.itextpdf.text.Font.BOLD, com.itextpdf.text.BaseColor(62, 39, 35)) // Espresso
            val headerFont = com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 12f, com.itextpdf.text.Font.BOLD, com.itextpdf.text.BaseColor.DARK_GRAY)
            val subHeaderFont = com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10f, com.itextpdf.text.Font.ITALIC, com.itextpdf.text.BaseColor.GRAY)
            val normalFont = com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10f, com.itextpdf.text.Font.NORMAL)
            val boldFont = com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10f, com.itextpdf.text.Font.BOLD)

            // Draw Professional Page Border
            val canvas = writer.directContent
            canvas.setColorStroke(com.itextpdf.text.BaseColor(62, 39, 35))
            canvas.setLineWidth(2f)
            canvas.rectangle(20f, 20f, document.pageSize.width - 40f, document.pageSize.height - 40f)
            canvas.stroke()

            // 1. Header Section
            val title = Paragraph("System Configuration Spread International FZE", mainTitleFont)
            title.alignment = com.itextpdf.text.Element.ALIGN_CENTER
            document.add(title)
            
            val auditTitle = Paragraph("Global Standard Asset Provisioning & Compliance Audit", subHeaderFont)
            auditTitle.alignment = com.itextpdf.text.Element.ALIGN_CENTER
            document.add(auditTitle)
            
            document.add(Paragraph("\n"))
            val line = com.itextpdf.text.pdf.draw.LineSeparator(1f, 100f, com.itextpdf.text.BaseColor(62, 39, 35), com.itextpdf.text.Element.ALIGN_CENTER, -2f)
            document.add(com.itextpdf.text.Chunk(line))
            document.add(Paragraph("\n"))

            // 2. Machine Specifications
            val infoTable = PdfPTable(2)
            infoTable.widthPercentage = 100f
            
            fun addInfoRow(key: String, value: String) {
                val c1 = PdfPCell(Phrase(key, boldFont)); c1.border = com.itextpdf.text.Rectangle.NO_BORDER; c1.paddingBottom = 5f
                val c2 = PdfPCell(Phrase(value, normalFont)); c2.border = com.itextpdf.text.Rectangle.NO_BORDER; c2.paddingBottom = 5f
                infoTable.addCell(c1); infoTable.addCell(c2)
            }
            
            addInfoRow("Client Entity:", clientName)
            addInfoRow("Machine Model:", deviceModel)
            addInfoRow("Primary Asset ID:", assetTag)
            addInfoRow("Audit Timestamp:", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()))
            document.add(infoTable)

            // 3. Peripherals Table
            if (peripherals.isNotEmpty()) {
                document.add(Paragraph("\nCONNECTED INFRASTRUCTURE PERIPHERALS", headerFont))
                document.add(Paragraph("\n"))
                val pTable = PdfPTable(2)
                pTable.widthPercentage = 100f
                pTable.setWidths(floatArrayOf(1f, 2f))
                
                for (p in peripherals) {
                    pTable.addCell(PdfPCell(Phrase(p.first, boldFont)))
                    pTable.addCell(PdfPCell(Phrase(p.second, normalFont)))
                }
                document.add(pTable)
            }

            // 4. Technical Checklist
            document.add(Paragraph("\nTECHNICAL COMPLIANCE CHECKLIST", headerFont))
            document.add(Paragraph("\n"))

            val table = PdfPTable(2)
            table.widthPercentage = 100f
            table.setWidths(floatArrayOf(4f, 1f))
            
            for (cp in checkpoints) {
                val c1 = PdfPCell(Phrase(cp.first, normalFont)); c1.setPadding(6f)
                table.addCell(c1)
                
                val c2 = PdfPCell(Phrase(cp.second, boldFont)); c2.setPadding(6f); c2.horizontalAlignment = com.itextpdf.text.Element.ALIGN_CENTER
                when(cp.second) {
                    "Yes" -> c2.backgroundColor = com.itextpdf.text.BaseColor(230, 255, 240)
                    "No" -> c2.backgroundColor = com.itextpdf.text.BaseColor(255, 235, 235)
                }
                table.addCell(c2)
            }
            document.add(table)

            if (remarks.isNotBlank()) {
                document.add(Paragraph("\nENGINEER AUDIT REMARKS", headerFont))
                document.add(Paragraph(remarks, normalFont))
            }

            // Footer
            document.add(Paragraph("\n\n\n__________________________________________", normalFont))
            document.add(Paragraph("Authorized Certified IT Engineer Signature", subHeaderFont))

            document.close()
            sharePdf(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error generating report: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun sharePdf(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            context.applicationContext.packageName + ".provider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        val chooser = Intent.createChooser(intent, "Open PDF")
        context.startActivity(chooser)
    }
}
