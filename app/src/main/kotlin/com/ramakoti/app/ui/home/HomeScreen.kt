package com.ramakoti.app.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramakoti.app.R
import com.ramakoti.app.core.util.CountFormatter
import com.ramakoti.app.ui.components.AnimatedCounter
import com.ramakoti.app.ui.components.ChantPickerSheet
import com.ramakoti.app.ui.components.CustomChantEditorDialog
import com.ramakoti.app.ui.components.DestructiveConfirmDialog
import com.ramakoti.app.ui.components.PrimaryPillButton
import com.ramakoti.app.ui.components.PulseRing
import com.ramakoti.app.ui.components.RamakotiCard
import com.ramakoti.app.ui.components.SecondaryPillButton
import com.ramakoti.app.ui.components.resolvedName
import kotlinx.coroutines.launch

/**
 * Home screen — the primary chanting surface.
 *
 * Layout is a vertical stack of premium-styled cards:
 *  1. Hero card with the app name + tagline and gentle gradient background.
 *  2. Selected chant card.
 *  3. Live counter with animated pulse ring while listening.
 *  4. Primary + secondary action row.
 *  5. Today / total summary tiles.
 *
 * The screen also owns the mic-permission flow and hosts the chant picker,
 * chant editor, and delete-confirmation dialogs.
 */
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showMicRationale by rememberSaveable { mutableStateOf(false) }
    var showMicDenied by rememberSaveable { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onStartClick()
        else {
            viewModel.onPermissionDenied()
            showMicDenied = true
        }
    }

    val hasMicPermission: () -> Boolean = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
    }

    val requestStart: () -> Unit = {
        if (hasMicPermission()) viewModel.onStartClick()
        else showMicRationale = true
    }

    LaunchedEffect(state.sessionCount) {
        if (state.sessionCount > 0 && state.hapticsEnabled) {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(state.transientMessage) {
        state.transientMessage?.let { message ->
            scope.launch {
                snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
                viewModel.clearTransientMessage()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(20.dp))

            HeroCard()

            Spacer(Modifier.height(14.dp))

            SelectedChantRow(
                chantName = state.selectedChant.resolvedName(),
                onChangeChant = viewModel::onChangeChantRequested,
                enabled = state.status != SessionStatus.RUNNING
            )

            Spacer(Modifier.height(14.dp))

            SessionCard(
                sessionCount = state.sessionCount,
                status = state.status,
                listening = state.listening,
                partial = state.partialHypothesis
            )

            Spacer(Modifier.height(18.dp))

            ControlsRow(
                status = state.status,
                canStart = state.speechAvailable,
                onStart = requestStart,
                onPause = viewModel::onPauseClick,
                onResume = viewModel::onResumeClick,
                onStop = viewModel::onStopClick,
                onReset = viewModel::onResetRequested
            )

            Spacer(Modifier.height(22.dp))

            SummaryRow(
                todayCount = state.todayCount,
                totalCount = state.totalCount
            )

            if (!state.speechAvailable) {
                Spacer(Modifier.height(16.dp))
                UnavailableCard()
            }

            Spacer(Modifier.height(28.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data -> Snackbar(snackbarData = data) }
    }

    // ---- Sheets & dialogs ---------------------------------------------

    if (state.chantPickerVisible) {
        ChantPickerSheet(
            selected = state.selectedChant,
            chants = state.availableChants,
            onDismiss = viewModel::onChantPickerDismissed,
            onSelected = viewModel::onChantSelected,
            onAddCustom = viewModel::onAddCustomChantRequested,
            onEditCustom = viewModel::onEditCustomChantRequested,
            onDeleteCustom = viewModel::onDeleteCustomChantRequested
        )
    }

    state.chantEditor?.let { editorState ->
        CustomChantEditorDialog(
            existing = editorState.editing,
            onDismiss = viewModel::onCustomChantEditorDismissed,
            onSave = viewModel::onCustomChantSaved
        )
    }

    state.chantPendingDelete?.let { chant ->
        DestructiveConfirmDialog(
            title = stringResource(R.string.custom_chant_delete_title),
            message = stringResource(R.string.custom_chant_delete_message, chant.resolvedName()),
            onConfirm = viewModel::onDeleteCustomChantConfirmed,
            onDismiss = viewModel::onDeleteCustomChantDismissed
        )
    }

    if (state.resetDialogVisible) {
        AlertDialog(
            onDismissRequest = viewModel::onResetDismissed,
            confirmButton = {
                TextButton(onClick = viewModel::onResetConfirmed) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onResetDismissed) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            title = { Text(stringResource(R.string.reset_dialog_title)) },
            text = { Text(stringResource(R.string.reset_dialog_message)) }
        )
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            confirmButton = {
                TextButton(onClick = {
                    showMicRationale = false
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationale = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            title = { Text(stringResource(R.string.permission_mic_rationale_title)) },
            text = { Text(stringResource(R.string.permission_mic_rationale_message)) }
        )
    }

    if (showMicDenied) {
        AlertDialog(
            onDismissRequest = { showMicDenied = false },
            confirmButton = {
                TextButton(onClick = { showMicDenied = false }) {
                    Text(stringResource(R.string.action_dismiss))
                }
            },
            title = { Text(stringResource(R.string.permission_mic_denied_title)) },
            text = { Text(stringResource(R.string.permission_mic_denied_message)) }
        )
    }
}

// ---- Sub-composables ---------------------------------------------------

@Composable
private fun HeroCard() {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer
        )
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }
        }
    }
}

@Composable
private fun SelectedChantRow(
    chantName: String,
    onChangeChant: () -> Unit,
    enabled: Boolean
) {
    RamakotiCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onChangeChant),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_selected_chant),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = chantName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = stringResource(R.string.home_change_chant),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SessionCard(
    sessionCount: Int,
    status: SessionStatus,
    listening: Boolean,
    partial: String
) {
    RamakotiCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 32.dp, horizontal = 20.dp),
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.home_session_count),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(220.dp)
            ) {
                PulseRing(active = listening && status == SessionStatus.RUNNING)
                AnimatedCounter(
                    value = sessionCount,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics {
                        contentDescription = "Current session count: $sessionCount"
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            StatusPill(status = status, listening = listening)
            AnimatedVisibility(
                visible = partial.isNotBlank() && status == SessionStatus.RUNNING,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${stringResource(R.string.home_partial_prefix)} $partial",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: SessionStatus, listening: Boolean) {
    val (bg, fg, label) = when (status) {
        SessionStatus.RUNNING -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            if (listening) stringResource(R.string.home_listening)
            else stringResource(R.string.home_idle)
        )
        SessionStatus.PAUSED -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            stringResource(R.string.home_paused)
        )
        SessionStatus.IDLE -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.home_idle)
        )
        SessionStatus.ERROR -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            stringResource(R.string.error_speech_unavailable)
        )
    }
    Box(
        modifier = Modifier
            .background(color = bg, shape = RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

@Composable
private fun ControlsRow(
    status: SessionStatus,
    canStart: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        when (status) {
            SessionStatus.IDLE, SessionStatus.ERROR -> {
                PrimaryPillButton(
                    text = stringResource(R.string.home_start),
                    onClick = onStart,
                    enabled = canStart,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SessionStatus.RUNNING -> {
                PrimaryPillButton(
                    text = stringResource(R.string.home_pause),
                    onClick = onPause,
                    icon = Icons.Filled.Pause,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
            SessionStatus.PAUSED -> {
                PrimaryPillButton(
                    text = stringResource(R.string.home_resume),
                    onClick = onResume,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (status != SessionStatus.IDLE && status != SessionStatus.ERROR) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryPillButton(
                    text = stringResource(R.string.home_stop),
                    onClick = onStop,
                    icon = Icons.Filled.Stop,
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    text = stringResource(R.string.home_reset),
                    onClick = onReset,
                    icon = Icons.Filled.RestartAlt,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(todayCount: Int, totalCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            label = stringResource(R.string.home_today_count),
            value = todayCount,
            semanticsDescription = stringResource(R.string.cd_today_count),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            label = stringResource(R.string.home_total_count),
            value = totalCount,
            semanticsDescription = stringResource(R.string.cd_total_count),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryCard(
    label: String,
    value: Int,
    semanticsDescription: String,
    modifier: Modifier = Modifier
) {
    RamakotiCard(
        modifier = modifier.heightIn(min = 110.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = CountFormatter.format(value),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { contentDescription = "$semanticsDescription: $value" }
            )
        }
    }
}

@Composable
private fun UnavailableCard() {
    RamakotiCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.MicOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.error_speech_unavailable),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
