package com.ramakoti.app.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramakoti.app.BuildConfig
import com.ramakoti.app.R
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.ui.components.ChantPickerSheet
import com.ramakoti.app.ui.components.RamakotiCard
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun SettingsScreen(
    onNavigateToAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> viewModel.onReminderToggled(granted) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(
            uri = uri,
            successTemplate = { count -> "Backup saved ($count sessions)" },
            failureMessage = "Could not create backup."
        )
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(
            uri = uri,
            successTemplate = { count -> "Backup restored: $count sessions" },
            failureMessage = "Could not restore backup file."
        )
    }

    LaunchedEffect(state.message) {
        state.message?.let { msg ->
            scope.launch {
                snackbarHostState.showSnackbar(msg)
                viewModel.consumeMessage()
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
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(16.dp))

            SectionCard(title = stringResource(R.string.settings_appearance)) {
                SettingRow(
                    title = stringResource(R.string.settings_theme),
                    value = state.preferences.themeMode.label(),
                    onClick = viewModel::onThemePickerRequested
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        subtitle = stringResource(R.string.settings_dynamic_color_summary),
                        checked = state.preferences.useDynamicColor,
                        onCheckedChange = viewModel::onDynamicColorToggled
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            SectionCard(title = stringResource(R.string.settings_chanting)) {
                SettingRow(
                    title = stringResource(R.string.settings_default_chant),
                    value = stringResource(viewModel.currentChant().displayNameRes),
                    onClick = viewModel::onChantPickerRequested
                )
                SettingSwitchRow(
                    title = stringResource(R.string.settings_haptics),
                    subtitle = stringResource(R.string.settings_haptics_summary),
                    checked = state.preferences.hapticsEnabled,
                    onCheckedChange = viewModel::onHapticsToggled
                )
                SettingSwitchRow(
                    title = stringResource(R.string.settings_sound),
                    subtitle = stringResource(R.string.settings_sound_summary),
                    checked = state.preferences.soundEnabled,
                    onCheckedChange = viewModel::onSoundToggled
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionCard(title = stringResource(R.string.settings_reminders)) {
                SettingSwitchRow(
                    title = stringResource(R.string.settings_reminder_enabled),
                    subtitle = stringResource(R.string.settings_reminder_summary),
                    checked = state.preferences.reminderEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.onReminderToggled(enabled)
                        }
                    }
                )
                SettingRow(
                    title = stringResource(R.string.settings_reminder_time),
                    value = formatTime(state.preferences.reminderHour, state.preferences.reminderMinute),
                    onClick = viewModel::onReminderTimeRequested
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionCard(title = stringResource(R.string.settings_data)) {
                SettingRow(
                    title = stringResource(R.string.settings_backup),
                    value = null,
                    subtitle = stringResource(R.string.settings_backup_summary),
                    onClick = { exportLauncher.launch("ramakoti-backup.json") }
                )
                SettingRow(
                    title = stringResource(R.string.settings_restore),
                    value = null,
                    subtitle = stringResource(R.string.settings_restore_summary),
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionCard(title = stringResource(R.string.settings_about_section)) {
                SettingRow(
                    title = stringResource(R.string.settings_about),
                    value = null,
                    onClick = onNavigateToAbout
                )
                SettingRow(
                    title = stringResource(R.string.settings_version),
                    value = BuildConfig.VERSION_NAME,
                    onClick = null
                )
            }
            Spacer(Modifier.height(32.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) { data -> Snackbar(snackbarData = data) }
    }

    if (state.themePickerVisible) {
        ThemePickerDialog(
            selected = state.preferences.themeMode,
            onDismiss = viewModel::onThemePickerDismissed,
            onSelect = viewModel::onThemeSelected
        )
    }

    if (state.chantPickerVisible) {
        ChantPickerSheet(
            selected = viewModel.currentChant(),
            onDismiss = viewModel::onChantPickerDismissed,
            onSelected = viewModel::onChantSelected
        )
    }

    if (state.timePickerVisible) {
        ReminderTimePicker(
            initialHour = state.preferences.reminderHour,
            initialMinute = state.preferences.reminderMinute,
            onDismiss = viewModel::onReminderTimeDismissed,
            onConfirm = viewModel::onReminderTimeChosen
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )
        RamakotiCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(4.dp)
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String?,
    subtitle: String? = null,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThemePickerDialog(
    selected: ThemeMode,
    onDismiss: () -> Unit,
    onSelect: (ThemeMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_dismiss)) }
        },
        icon = { Icon(imageVector = Icons.Filled.NightsStay, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_theme)) },
        text = {
            Column {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(mode) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == selected, onClick = { onSelect(mode) })
                        Spacer(Modifier.size(8.dp))
                        Text(text = mode.label(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    )
}

@Composable
private fun ReminderTimePicker(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                TimePicker(state = pickerState)
            }
        }
    )
}

@Composable
private fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
)

private fun formatTime(hour: Int, minute: Int): String {
    val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    return time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))
}

