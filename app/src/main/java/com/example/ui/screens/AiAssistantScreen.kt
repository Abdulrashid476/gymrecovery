package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.ai.MessageTone
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.InfoNoticeBanner
import com.example.ui.viewmodel.GymWorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
  state: GymWorkspaceUiState,
  initialSubTab: Int = 0,
  onGenerateInsights: () -> Unit,
  onAskQuestion: (String) -> Unit,
  onDraftMessage: (Long, MessageTone) -> Unit,
  onUpdateDraftText: (String) -> Unit,
  onSaveDraftAsReminder: (Long, String) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
  var questionText by remember { mutableStateOf("") }
  var selectedTone by remember { mutableStateOf(MessageTone.FRIENDLY_CHECK_IN) }
  var memberMenuExpanded by remember { mutableStateOf(false) }

  val nonArchivedMembers = remember(state.allMembers) {
    state.allMembers.filter { it.member.status != "ARCHIVED" }
  }
  var selectedMemberId by remember(state.aiState.draftMemberId, nonArchivedMembers) {
    mutableStateOf(
      state.aiState.draftMemberId ?: nonArchivedMembers.firstOrNull()?.member?.id ?: 0L
    )
  }

  val clipboard = LocalClipboardManager.current

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("ai_assistant_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text("AI Retention & Owner Assistant", style = MaterialTheme.typography.headlineSmall)
    }

    item { AiSampleNoticeBanner() }

    item {
      InfoNoticeBanner(
        text = "Privacy Guard: Private owner notes, emergency contacts, emails, and phone numbers are never included in AI prompts."
      )
    }

    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Insights", "Owner Q&A", "Message Draft").forEachIndexed { idx, label ->
          SegmentedButton(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
          ) {
            Text(label)
          }
        }
      }
    }

    when (selectedTab) {
      0 -> {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Retention Insights", style = MaterialTheme.typography.titleMedium)
              Text(
                "Summarizes attendance trends, flagged inactive members, and renewal risk signals using your authorized gym data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = onGenerateInsights,
                enabled = !state.aiState.isGenerating,
                modifier = Modifier.fillMaxWidth().testTag("ai_generate_insights_button"),
              ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                Text(" Analyze Gym Retention", modifier = Modifier.padding(start = 6.dp))
              }
              val insights = state.aiState.retentionInsights
              if (insights != null) {
                Text(insights.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(insights.body, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }

      1 -> {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Ask About Your Gym", style = MaterialTheme.typography.titleMedium)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(
                    "How many memberships expire this month?",
                    "Which members have not visited recently?",
                    "What is my revenue this month?",
                  )
                  .forEach { presetQ ->
                    FilterChip(
                      selected = questionText == presetQ,
                      onClick = {
                        questionText = presetQ
                        onAskQuestion(presetQ)
                      },
                      label = { Text(presetQ) },
                    )
                  }
              }

              OutlinedTextField(
                value = questionText,
                onValueChange = { questionText = it },
                label = { Text("Ask a question about members, renewals, or revenue") },
                modifier = Modifier.fillMaxWidth().testTag("ai_question_input"),
              )

              Button(
                onClick = { onAskQuestion(questionText) },
                enabled = questionText.isNotBlank() && !state.aiState.isGenerating,
                modifier = Modifier.fillMaxWidth().testTag("ai_ask_button"),
              ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                Text(" Ask Assistant", modifier = Modifier.padding(start = 6.dp))
              }

              val answer = state.aiState.assistantAnswer
              if (answer != null) {
                Text(answer.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(answer.body, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }

      else -> {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Draft Renewal / Re-Engagement Message", style = MaterialTheme.typography.titleMedium)
              if (nonArchivedMembers.isEmpty()) {
                Text(
                  "Add a member first to generate a personalized outreach draft.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                val selectedMemberName =
                  nonArchivedMembers.firstOrNull { it.member.id == selectedMemberId }?.member?.fullName
                    ?: "Select Member"

                ExposedDropdownMenuBox(
                  expanded = memberMenuExpanded,
                  onExpandedChange = { memberMenuExpanded = it },
                ) {
                  OutlinedTextField(
                    value = selectedMemberName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Member") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenuExpanded) },
                    modifier =
                      Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                  )
                  ExposedDropdownMenu(
                    expanded = memberMenuExpanded,
                    onDismissRequest = { memberMenuExpanded = false },
                  ) {
                    nonArchivedMembers.forEach { m ->
                      DropdownMenuItem(
                        text = { Text("${m.member.fullName} (${m.effectiveDaysInactive}d inactive)") },
                        onClick = {
                          selectedMemberId = m.member.id
                          memberMenuExpanded = false
                        },
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  MessageTone.entries.forEach { tone ->
                    FilterChip(
                      selected = selectedTone == tone,
                      onClick = { selectedTone = tone },
                      label = { Text(tone.label) },
                    )
                  }
                }

                Button(
                  onClick = { onDraftMessage(selectedMemberId, selectedTone) },
                  enabled = selectedMemberId > 0L && !state.aiState.isGenerating,
                  modifier = Modifier.fillMaxWidth().testTag("ai_generate_draft_button"),
                ) {
                  Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                  Text(" Generate Editable Draft", modifier = Modifier.padding(start = 6.dp))
                }

                if (state.aiState.draftedMessage.isNotBlank()) {
                  Text(
                    state.aiState.draftTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  OutlinedTextField(
                    value = state.aiState.draftedMessage,
                    onValueChange = onUpdateDraftText,
                    label = { Text("Review & Edit Before Sending") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("ai_draft_editor"),
                  )
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = {
                        clipboard.setText(AnnotatedString(state.aiState.draftedMessage))
                        onShowMessage("Draft copied to clipboard.")
                      },
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                      Text(" Copy", modifier = Modifier.padding(start = 4.dp))
                    }
                    Button(
                      onClick = { onSaveDraftAsReminder(selectedMemberId, state.aiState.draftedMessage) },
                      modifier = Modifier.weight(1f),
                    ) {
                      Text("Save to Reminder Log")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
