package com.unshoo.pixelmusic.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.unshoo.pixelmusic.ui.theme.RoundedSans
import androidx.compose.ui.res.stringResource
import com.unshoo.pixelmusic.R
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun SavePresetDialog(
    existingNames: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }

    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = if (dark) Color(0xFF91D8D3) else Color(0xFF006B67)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(text = stringResource(R.string.equalizer_save_custom_preset_title), fontFamily = RoundedSans)
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.equalizer_save_custom_preset_body),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { 
                        name = it
                        isError = false
                        duplicate = false
                    },
                    label = { Text(stringResource(R.string.equalizer_preset_name_label)) },
                    singleLine = true,
                    isError = isError,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent, focusedLabelColor = accent, cursorColor = accent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                )
                if (isError) {
                    Text(
                        text = if (duplicate) "A preset with this name already exists" else stringResource(R.string.error_name_empty),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = if (dark) Color(0xFF003733) else Color.White),
                onClick = {
                    if (name.isBlank()) {
                        isError = true
                    } else if (existingNames.any { it.equals(name.trim(), ignoreCase = true) } || name.trim().equals("custom", ignoreCase = true)) {
                        duplicate = true
                        isError = true
                    } else {
                        onSave(name.trim())
                        onDismiss()
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    )
}

@Composable
fun RenamePresetDialog(
    currentName: String,
    existingNames: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var isError by remember { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.equalizer_rename_preset_title), fontFamily = RoundedSans)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        isError = false
                        duplicate = false
                    },
                    label = { Text(stringResource(R.string.equalizer_preset_name_label)) },
                    singleLine = true,
                    isError = isError,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isError) {
                    Text(
                        text = if (duplicate) "A preset with this name already exists" else stringResource(R.string.error_name_empty),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        isError = true
                    } else if (name.trim().equals("custom", ignoreCase = true) || existingNames.any { !it.equals(currentName, ignoreCase = true) && it.equals(name.trim(), ignoreCase = true) }) {
                        duplicate = true
                        isError = true
                    } else {
                        onRename(name.trim())
                        onDismiss()
                    }
                }
            ) {
                Text(stringResource(R.string.action_rename))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    )
}
