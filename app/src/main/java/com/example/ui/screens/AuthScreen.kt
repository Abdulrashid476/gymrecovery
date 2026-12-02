package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.AuthUiState

@Composable
fun AuthScreen(
  authState: AuthUiState,
  themeMode: ThemeMode,
  onToggleTheme: () -> Unit,
  onSetRegisterMode: (Boolean) -> Unit,
  onLogin: (String, String) -> Unit,
  onRegister: (String, String, String, String) -> Unit,
  onTryDemo: () -> Unit,
) {
  var fullName by remember { mutableStateOf("") }
  var gymName by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(MaterialTheme.shapes.small)
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            Column {
              Text("GymRecovery AI", style = MaterialTheme.typography.titleLarge)
              Text(
                "Owner Retention & Operations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          ThemeToggleButton(themeMode = themeMode, onToggle = onToggleTheme)
        }

        Box(
          modifier =
            Modifier.fillMaxWidth().height(164.dp).clip(MaterialTheme.shapes.large)
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_gym_hero_banner),
            contentDescription = "Modern fitness studio interior",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                  )
                )
                .padding(16.dp),
            contentAlignment = Alignment.BottomStart,
          ) {
            Column {
              Text(
                text = "Recover inactive members before they churn.",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Isolated per-gym workspace • PBKDF2-secured owner accounts",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.86f),
              )
            }
          }
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              SegmentedButton(
                selected = !authState.isRegisterMode,
                onClick = { onSetRegisterMode(false) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("auth_tab_login"),
              ) {
                Text("Owner Login")
              }
              SegmentedButton(
                selected = authState.isRegisterMode,
                onClick = { onSetRegisterMode(true) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("auth_tab_register"),
              ) {
                Text("Register Gym")
              }
            }

            if (authState.isRegisterMode) {
              OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Owner Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
              )
              OutlinedTextField(
                value = gymName,
                onValueChange = { gymName = it },
                label = { Text("Gym Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth_gym_name_input"),
              )
            }

            OutlinedTextField(
              value = email,
              onValueChange = { email = it },
              label = { Text("Owner Email") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
            )

            OutlinedTextField(
              value = password,
              onValueChange = { password = it },
              label = { Text("Password (min 8 characters)") },
              singleLine = true,
              visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                  Icon(
                    imageVector =
                      if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (showPassword) "Hide password" else "Show password",
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
            )

            if (authState.errorMessage != null) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.small,
              ) {
                Text(
                  text = authState.errorMessage,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }
            }

            Button(
              onClick = {
                if (authState.isRegisterMode) {
                  onRegister(fullName, email, gymName, password)
                } else {
                  onLogin(email, password)
                }
              },
              enabled = !authState.isLoading,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_submit_button"),
            ) {
              if (authState.isLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.Lock,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(if (authState.isRegisterMode) "Create Gym Account" else "Sign In")
              }
            }

            HorizontalDivider()

            OutlinedButton(
              onClick = onTryDemo,
              enabled = !authState.isLoading,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_demo_button"),
            ) {
              Text("Explore Demo Gym (Sample Data)")
            }
          }
        }
      }
    }
  }
}
