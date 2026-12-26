package com.argos.networking

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun ResultActions(
    text: String,
    subject: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText(subject, text))
            Toast.makeText(context, "$subject copied", Toast.LENGTH_SHORT).show()
        }) {
            AppIcon("content_copy", "Copy $subject")
            Text("Copy", color = MaterialTheme.colorScheme.primary)
        }
        TextButton(onClick = {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Share $subject"))
        }) {
            AppIcon("share", "Share $subject")
            Text("Share", color = MaterialTheme.colorScheme.primary)
        }
    }
}
