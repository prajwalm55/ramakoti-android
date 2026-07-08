package com.ramakoti.app.ui.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramakoti.app.R
import com.ramakoti.app.core.util.CountFormatter
import com.ramakoti.app.ui.components.DestructiveConfirmDialog
import com.ramakoti.app.ui.components.PrimaryPillButton
import com.ramakoti.app.ui.components.RamakotiCard
import com.ramakoti.app.ui.components.SecondaryPillButton

@Composable
fun GoalsScreen(viewModel: GoalsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.goals_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(16.dp))

        val goal = state.goal
        if (goal == null) {
            NoGoalCard(onCreate = viewModel::showEditor)
        } else {
            ActiveGoalCard(
                target = goal.target,
                current = state.currentTotal,
                completed = goal.completedAtMs != null,
                onEdit = viewModel::showEditor,
                onDelete = viewModel::requestDelete
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (state.editorVisible) {
        GoalEditorDialog(
            initialValue = state.goal?.target,
            onDismiss = viewModel::hideEditor,
            onSubmit = viewModel::submitGoal
        )
    }

    if (state.deleteConfirmVisible) {
        DestructiveConfirmDialog(
            title = stringResource(R.string.delete_goal_title),
            message = stringResource(R.string.delete_goal_message),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
private fun NoGoalCard(onCreate: () -> Unit) {
    RamakotiCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.goals_no_goal_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.goals_no_goal_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            PrimaryPillButton(
                text = stringResource(R.string.goals_set_goal),
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ActiveGoalCard(
    target: Int,
    current: Int,
    completed: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ratio = if (target <= 0) 0f else (current.toFloat() / target).coerceIn(0f, 1f)
    val percent = (ratio * 100).toInt()
    val remaining = (target - current).coerceAtLeast(0)

    RamakotiCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.goals_current_goal),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.goals_progress, current, target),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.goals_percent, percent),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (completed) stringResource(R.string.goals_completed)
                else stringResource(R.string.goals_remaining, remaining),
                style = MaterialTheme.typography.bodyMedium,
                color = if (completed) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryPillButton(
                    text = stringResource(R.string.goals_edit_goal),
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    text = stringResource(R.string.goals_delete_goal),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GoalEditorDialog(
    initialValue: Int?,
    onDismiss: () -> Unit,
    onSubmit: (Int) -> Unit
) {
    var text by rememberSaveable(initialValue) { mutableStateOf(initialValue?.toString().orEmpty()) }
    val presets = listOf(1_000, 10_000, 100_000, 1_000_000)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val parsed = text.filter { it.isDigit() }.toIntOrNull() ?: return@Button
                    onSubmit(parsed)
                },
                enabled = text.filter { it.isDigit() }.toIntOrNull()?.let { it > 0 } == true
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        title = { Text(stringResource(R.string.goals_set_goal)) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = { text = preset.toString() },
                            label = { Text(CountFormatter.format(preset)) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { newText -> text = newText.filter { it.isDigit() }.take(9) },
                    label = { Text(stringResource(R.string.goals_custom_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}
