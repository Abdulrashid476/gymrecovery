package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.GymWorkspaceUiState

@Composable
fun SettingsScreen(
  state: GymWorkspaceUiState,
  themeMode: ThemeMode,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetAutoReminders: (Boolean) -> Unit,
  onUpdateProfile: (
    fullName: String,
    gymName: String,
    email: String,
    inactivityDays: Int,
    expiringWindowDays: Int,
    onResult: (String?) -> Unit,
  ) -> Unit,
  onChangePassword: (
    currentPassword: String,
    newPassword: String,
    onResult: (String?) -> Unit,
  ) -> Unit,
  onLoadSampleData: () -> Unit,
  onClearSampleData: () -> Unit,
  onLogout: () -> Unit,
) {
  val owner = state.owner
  var fullName by remember(owner?.id) { mutableStateOf(owner?.fullName ?: "") }
  var gymName by remember(owner?.id) { mutableStateOf(owner?.gymName ?: "") }
  var email by remember(owner?.id) { mutableStateOf(owner?.email ?: "") }
  var inactivityDaysText by remember(owner?.id) {
    mutableStateOf((owner?.inactivityThresholdDays ?: 14).toString())
  }
  var expiringDaysText by remember(owner?.id) {
    mutableStateOf((owner?.expiringSoonWindowDays ?: 7).toString())
  }
  var profileError by remember { mutableStateOf<String?>(null) }

  var currentPassword by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var passwordError by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("settings_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item { Text("Gym & Account Settings", style = MaterialTheme.typography.headlineSmall) }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Appearance", style = MaterialTheme.typography.titleMedium)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                selected = themeMode == mode,
                onClick = { onSetThemeMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size),
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
              ) {
                Text(mode.label)
              }
            }
          }
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Owner Profile & Retention Thresholds", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Owner Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = gymName,
            onValueChange = { gymName = it },
            label = { Text("Gym Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Owner Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = inactivityDaysText,
              onValueChange = { inactivityDaysText = it },
              label = { Text("Inactivity Days") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("settings_inactivity_days"),
            )
            OutlinedTextField(
              value = expiringDaysText,
              onValueChange = { expiringDaysText = it },
              label = { Text("Expiring Window") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("settings_expiring_days"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("In-App Reminder Queue", style = MaterialTheme.typography.bodyMedium)
              Text(
                "Surface expiring & inactive alerts in Renewals",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(checked = state.autoRemindersEnabled, onCheckedChange = onSetAutoReminders)
          }

          if (profileError != null) {
            Text(profileError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }

          Button(
            onClick = {
              val inact = inactivityDaysText.toIntOrNull()
              val exp = expiringDaysText.toIntOrNull()
              if (inact == null || inact !in 1..180) {
                profileError = "Inactivity days must be between 1 and 180."
                return@Button
              }
              if (exp == null || exp !in 1..60) {
                profileError = "Expiring window must be between 1 and 60 days."
                return@Button
              }
              onUpdateProfile(fullName, gymName, email, inact, exp) { err -> profileError = err }
            },
            modifier = Modifier.fillMaxWidth().testTag("settings_save_profile_button"),
          ) {
            Text("Save Profile & Rules")
          }
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Security & Password", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(
            value = currentPassword,
            onValueChange = { currentPassword = it },
            label = { Text("Current Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = newPassword,
            onValueChange = { newPassword = it },
            label = { Text("New Password (min 8 chars)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
          )
          if (passwordError != null) {
            Text(passwordError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
          OutlinedButton(
            onClick = {
              onChangePassword(currentPassword, newPassword) { err ->
                passwordError = err
                if (err == null) {
                  currentPassword = ""
                  newPassword = ""
                }
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Update Password")
          }
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Diagnostics & Sample Data", style = MaterialTheme.typography.titleMedium)
          val health = state.healthReport
          if (health != null) {
            Text(
              "Health Check: ${health.statusLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              "Isolated records for this gym: ${health.memberCount} members • ${health.attendanceCount} check-ins • ${health.paymentCount} payments",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onLoadSampleData, modifier = Modifier.weight(1f)) {
              Text("Load Sample Data")
            }
            OutlinedButton(onClick = onClearSampleData, modifier = Modifier.weight(1f)) {
              Text("Clear Sample Data")
            }
          }
        }
      }
    }

    item {
      Button(
        onClick = onLogout,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().testTag("settings_logout_button"),
      ) {
        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
        Text(" Sign Out", modifier = Modifier.padding(start = 6.dp))
      }
    }
  }
}
