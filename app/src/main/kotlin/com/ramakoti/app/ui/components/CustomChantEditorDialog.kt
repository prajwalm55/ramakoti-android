package com.ramakoti.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ramakoti.app.R
import com.ramakoti.app.domain.model.Chant

/**
 * Add / edit dialog for a user-defined chant.
 *
 * If [existing] is null, this is an "Add" flow; otherwise the fields are
 * seeded with the existing values.
 */
@Composable
fun CustomChantEditorDialog(
    existing: Chant?,
    onDismiss: () -> Unit,
    onSave: (displayName: String, primaryPhrase: String, aliases: List<String>) -> Unit
) {
    var name by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.displayName.orEmpty())
    }
    var phrase by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.primaryPhrase.orEmpty())
    }
    var aliasesText by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.aliases?.joinToString(", ").orEmpty())
    }
    var showError by rememberSaveable(existing?.id) { mutableStateOf(false) }

    val trimmedName = name.trim()
    val trimmedPhrase = phrase.trim()
    val canSave = trimmedName.isNotEmpty() && trimmedPhrase.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null) },
        title = {
            Text(
                text = stringResource(
                    if (existing == null) R.string.custom_chant_editor_title_add
                    else R.string.custom_chant_editor_title_edit
                ),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.custom_chant_display_name_label)) },
                    placeholder = { Text(stringResource(R.string.custom_chant_display_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    isError = showError && trimmedName.isEmpty(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = phrase,
                    onValueChange = {
                        phrase = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.custom_chant_phrase_label)) },
                    placeholder = { Text(stringResource(R.string.custom_chant_phrase_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    isError = showError && trimmedPhrase.isEmpty(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = aliasesText,
                    onValueChange = { aliasesText = it },
                    label = { Text(stringResource(R.string.custom_chant_aliases_label)) },
                    placeholder = { Text(stringResource(R.string.custom_chant_aliases_hint)) },
                    supportingText = {
                        Text(
                            text = stringResource(R.string.custom_chant_aliases_helper),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.custom_chant_save_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!canSave) {
                        showError = true
                        return@Button
                    }
                    val aliases = aliasesText
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onSave(trimmedName, trimmedPhrase, aliases)
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
