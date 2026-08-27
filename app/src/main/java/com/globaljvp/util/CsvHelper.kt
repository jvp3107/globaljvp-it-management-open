package com.globaljvp.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.globaljvp.data.model.Ticket
import com.globaljvp.data.model.UserModel
import java.io.File
import java.io.FileWriter

object CsvHelper {
    fun generateTicketReportCsv(context: Context, tickets: List<Any>) {
        val typedTickets = tickets.filterIsInstance<Ticket>()
        if (typedTickets.isEmpty()) {
            Toast.makeText(context, "No tickets to export", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val fileName = "ITSM_Tickets_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)
            val writer = FileWriter(file)
            
            // Header
            writer.append("ID,Subject,Status,Priority,Requester,Company,Date\n")
            
            for (t in typedTickets) {
                writer.append("${t.id},\"${t.subject.replace("\"", "'")}\",${t.status},${t.priority},${t.name},${t.company},${t.date}\n")
            }
            
            writer.flush()
            writer.close()
            shareFile(context, file, "text/csv")
        } catch (e: Exception) {
            Toast.makeText(context, "CSV Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun generateUserReportCsv(context: Context, users: List<Any>) {
        val typedUsers = users.filterIsInstance<UserModel>()
        if (typedUsers.isEmpty()) {
            Toast.makeText(context, "No users to export", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val fileName = "ITSM_Users_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)
            val writer = FileWriter(file)
            
            // Header
            writer.append("Name,Email,Role,Company,Phone,Manager\n")
            
            for (u in typedUsers) {
                writer.append("${u.name},${u.email},${u.role},${u.company},${u.phone},${u.manager}\n")
            }
            
            writer.flush()
            writer.close()
            shareFile(context, file, "text/csv")
        } catch (e: Exception) {
            Toast.makeText(context, "CSV Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Report"))
    }
}
