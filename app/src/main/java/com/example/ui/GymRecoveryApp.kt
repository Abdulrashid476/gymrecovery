package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ai.AiRepository
import com.example.data.ai.MessageTone
import com.example.data.repository.GymRepository
import com.example.domain.MemberFilter
import com.example.ui.components.ThemeToggleButton
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MemberDetailScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.RenewalsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GymRecoveryTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.GymWorkspaceViewModel

object GymRoutes {
  const val DASHBOARD = "dashboard"
  const val MEMBERS = "members"
  const val ATTENDANCE = "attendance"
  const val PAYMENTS = "payments"
  const val RENEWALS = "renewals"
  const val REPORTS = "reports"
  const val AI_ASSISTANT = "ai_assistant"
  const val SETTINGS = "settings"
  const val MEMBER_DETAIL = "member_detail/{memberId}"

  fun memberDetail(memberId: Long) = "member_detail/$memberId"
}

private data class NavDestinationItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val allDestinations =
  listOf(
    NavDestinationItem(
      GymRoutes.DASHBOARD,
      "Dashboard",
      Icons.Filled.Dashboard,
      Icons.Outlined.Dashboard,
    ),
    NavDestinationItem(
      GymRoutes.MEMBERS,
      "Members",
      Icons.Filled.Group,
      Icons.Outlined.Group,
    ),
    NavDestinationItem(
      GymRoutes.ATTENDANCE,
      "Attendance",
      Icons.Filled.HowToReg,
      Icons.Outlined.HowToReg,
    ),
    NavDestinationItem(
      GymRoutes.RENEWALS,
      "Renewals",
      Icons.Filled.EventRepeat,
      Icons.Outlined.EventRepeat,
    ),
    NavDestinationItem(
      GymRoutes.PAYMENTS,
      "Payments",
      Icons.Filled.Payments,
      Icons.Outlined.Payments,
    ),
    NavDestinationItem(
      GymRoutes.REPORTS,
      "Reports",
      Icons.Filled.Assessment,
      Icons.Outlined.Assessment,
    ),
    NavDestinationItem(
      GymRoutes.AI_ASSISTANT,
      "AI",
      Icons.Filled.AutoAwesome,
      Icons.Outlined.AutoAwesome,
    ),
    NavDestinationItem(
      GymRoutes.SETTINGS,
      "Settings",
      Icons.Filled.Settings,
      Icons.Outlined.Settings,
    ),
  )

@Composable
fun GymRecoveryApp(
  repository: GymRepository,
  aiRepository: AiRepository,
) {
  val authViewModel: AuthViewModel =
    viewModel(factory = AuthViewModel.Factory(repository))
  val currentOwnerId by authViewModel.currentOwnerId.collectAsStateWithLifecycle()
  val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()
  val authState by authViewModel.authState.collectAsStateWithLifecycle()

  GymRecoveryTheme(themeMode = themeMode) {
    val ownerId = currentOwnerId
    if (ownerId == null) {
      AuthScreen(
        authState = authState,
        themeMode = themeMode,
        onToggleTheme = authViewModel::cycleThemeMode,
        onSetRegisterMode = authViewModel::setRegisterMode,
        onLogin = authViewModel::login,
        onRegister = authViewModel::register,
        onTryDemo = authViewModel::signInDemo,
      )
    } else {
      key(ownerId) {
        val workspaceViewModel: GymWorkspaceViewModel =
          viewModel(
            key = ownerId.toString(),
            factory = GymWorkspaceViewModel.Factory(ownerId, repository, aiRepository),
          )
        AuthenticatedWorkspace(
          viewModel = workspaceViewModel,
          themeMode = themeMode,
          onToggleTheme = authViewModel::cycleThemeMode,
          onSetThemeMode = authViewModel::setThemeMode,
          onLogout = authViewModel::logout,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(
  viewModel: GymWorkspaceViewModel,
  themeMode: ThemeMode,
  onToggleTheme: () -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onLogout: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: GymRoutes.DASHBOARD
  val snackbarHostState = remember { SnackbarHostState() }
  var showMoreSheet by remember { mutableStateOf(false) }
  var aiInitialTab by remember { mutableIntStateOf(0) }

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(GymRoutes.DASHBOARD) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 680.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = state.owner?.gymName ?: "GymRecovery AI",
              style = MaterialTheme.typography.titleLarge,
            )
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          actions = {
            IconButton(
              onClick = {
                aiInitialTab = 0
                navigateTopLevel(GymRoutes.AI_ASSISTANT)
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_ai_button"),
            ) {
              Icon(Icons.Outlined.AutoAwesome, contentDescription = "Open AI Assistant")
            }
            ThemeToggleButton(themeMode = themeMode, onToggle = onToggleTheme)
            IconButton(
              onClick = { navigateTopLevel(GymRoutes.SETTINGS) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("topbar_settings_button"),
            ) {
              Icon(Icons.Outlined.Settings, contentDescription = "Open Settings")
            }
          },
        )
      },
      bottomBar = {
        if (!isExpanded) {
          val primaryTabs = allDestinations.take(4)
          val secondaryRoutes = setOf(GymRoutes.PAYMENTS, GymRoutes.REPORTS, GymRoutes.AI_ASSISTANT, GymRoutes.SETTINGS)
          NavigationBar {
            primaryTabs.forEach { dest ->
              val selected =
                currentRoute == dest.route ||
                  (dest.route == GymRoutes.MEMBERS && currentRoute.startsWith("member_detail"))
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("nav_${dest.route}"),
              )
            }
            NavigationBarItem(
              selected = currentRoute in secondaryRoutes,
              onClick = { showMoreSheet = true },
              icon = {
                Icon(
                  imageVector =
                    if (currentRoute in secondaryRoutes) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
                  contentDescription = "More sections",
                )
              },
              label = { Text("More") },
              modifier = Modifier.testTag("nav_more"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isExpanded) {
          NavigationRail(modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState())) {
            allDestinations.forEach { dest ->
              val selected =
                currentRoute == dest.route ||
                  (dest.route == GymRoutes.MEMBERS && currentRoute.startsWith("member_detail"))
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
          VerticalDivider()
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          NavHost(
            navController = navController,
            startDestination = GymRoutes.DASHBOARD,
          ) {
            composable(GymRoutes.DASHBOARD) {
              DashboardScreen(
                state = state,
                onSelectDatePreset = viewModel::setDateRangePreset,
                onApplyCustomRange = viewModel::setCustomDateRange,
                onNavigateMembersWithFilter = { filter ->
                  viewModel.setMemberFilter(filter)
                  navigateTopLevel(GymRoutes.MEMBERS)
                },
                onOpenMemberDetail = { id -> navController.navigate(GymRoutes.memberDetail(id)) },
                onNavigateAttendance = { navigateTopLevel(GymRoutes.ATTENDANCE) },
                onNavigateRenewals = { navigateTopLevel(GymRoutes.RENEWALS) },
                onNavigatePayments = { navigateTopLevel(GymRoutes.PAYMENTS) },
                onNavigateAi = {
                  aiInitialTab = 0
                  navigateTopLevel(GymRoutes.AI_ASSISTANT)
                },
              )
            }

            composable(GymRoutes.MEMBERS) {
              MembersScreen(
                state = state,
                onSearchChange = viewModel::setMemberSearch,
                onFilterChange = viewModel::setMemberFilter,
                onSaveMember = viewModel::saveMember,
                onOpenMemberDetail = { id -> navController.navigate(GymRoutes.memberDetail(id)) },
              )
            }

            composable(
              route = GymRoutes.MEMBER_DETAIL,
              arguments = listOf(navArgument("memberId") { type = NavType.LongType }),
            ) { entry ->
              val memberId = entry.arguments?.getLong("memberId") ?: 0L
              MemberDetailScreen(
                memberId = memberId,
                state = state,
                onBack = { navController.popBackStack() },
                onCheckIn = { id, name -> viewModel.recordCheckIn(id, name) },
                onToggleArchive = viewModel::setMemberArchived,
                onRenew30Days = viewModel::renewMember30Days,
                onSaveMember = viewModel::saveMember,
                onSavePayment = viewModel::savePayment,
                onDraftMessage = { id ->
                  aiInitialTab = 2
                  viewModel.draftMessageForMember(id, MessageTone.FRIENDLY_CHECK_IN)
                  navigateTopLevel(GymRoutes.AI_ASSISTANT)
                },
              )
            }

            composable(GymRoutes.ATTENDANCE) {
              AttendanceScreen(
                state = state,
                onSelectDatePreset = viewModel::setDateRangePreset,
                onApplyCustomRange = viewModel::setCustomDateRange,
                onRecordCheckIn = { id, name, src -> viewModel.recordCheckIn(id, name, src) },
                onForceDuplicateCheckIn = viewModel::forceDuplicateCheckIn,
                onDismissDuplicatePrompt = viewModel::dismissDuplicatePrompt,
              )
            }

            composable(GymRoutes.PAYMENTS) {
              PaymentsScreen(
                state = state,
                onSearchChange = viewModel::setPaymentSearch,
                onSelectDatePreset = viewModel::setDateRangePreset,
                onApplyCustomRange = viewModel::setCustomDateRange,
                onSavePayment = viewModel::savePayment,
              )
            }

            composable(GymRoutes.RENEWALS) {
              RenewalsScreen(
                state = state,
                onMarkFollowUpCompleted = viewModel::markFollowUpCompleted,
                onUpdateReminderStatus = { m, status -> viewModel.updateReminderStatus(m, status) },
                onRenew30Days = viewModel::renewMember30Days,
                onDraftMessage = { id ->
                  aiInitialTab = 2
                  viewModel.draftMessageForMember(id, MessageTone.RENEWAL_REMINDER)
                  navigateTopLevel(GymRoutes.AI_ASSISTANT)
                },
                onOpenMemberDetail = { id -> navController.navigate(GymRoutes.memberDetail(id)) },
              )
            }

            composable(GymRoutes.REPORTS) {
              ReportsScreen(
                state = state,
                onSelectDatePreset = viewModel::setDateRangePreset,
                onApplyCustomRange = viewModel::setCustomDateRange,
                onSummarizeReport = viewModel::summarizeCurrentReport,
                buildMembersCsv = viewModel::buildMembersCsv,
                buildPaymentsCsv = viewModel::buildPaymentsCsv,
                buildAttendanceCsv = viewModel::buildAttendanceCsv,
                onShowMessage = viewModel::showMessage,
              )
            }

            composable(GymRoutes.AI_ASSISTANT) {
              AiAssistantScreen(
                state = state,
                initialSubTab = aiInitialTab,
                onGenerateInsights = viewModel::generateRetentionInsights,
                onAskQuestion = viewModel::askOwnerAssistant,
                onDraftMessage = viewModel::draftMessageForMember,
                onUpdateDraftText = viewModel::updateDraftMessage,
                onSaveDraftAsReminder = viewModel::saveDraftToMemberReminder,
                onShowMessage = viewModel::showMessage,
              )
            }

            composable(GymRoutes.SETTINGS) {
              SettingsScreen(
                state = state,
                themeMode = themeMode,
                onSetThemeMode = onSetThemeMode,
                onSetAutoReminders = viewModel::setAutoRemindersEnabled,
                onUpdateProfile = viewModel::updateOwnerProfile,
                onChangePassword = viewModel::changePassword,
                onLoadSampleData = viewModel::loadSampleData,
                onClearSampleData = viewModel::clearSampleData,
                onLogout = onLogout,
              )
            }
          }
        }
      }
    }
  }

  if (showMoreSheet) {
    ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          "More Tools",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        allDestinations.drop(4).forEach { dest ->
          ListItem(
            headlineContent = { Text(dest.label) },
            leadingContent = { Icon(dest.unselectedIcon, contentDescription = null) },
            modifier =
              Modifier.fillMaxWidth()
                .clickable {
                  showMoreSheet = false
                  if (dest.route == GymRoutes.AI_ASSISTANT) aiInitialTab = 0
                  navigateTopLevel(dest.route)
                }
                .testTag("more_${dest.route}"),
          )
        }
      }
    }
  }
}
