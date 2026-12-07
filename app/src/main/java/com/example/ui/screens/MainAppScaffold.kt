package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.signOutUser
import com.example.data.FirestoreRepository
import com.example.ui.theme.SlatePanel
import com.example.viewmodel.SimuKabelViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_WORKBENCH = "workbench"
const val ROUTE_LABS = "labs"
const val ROUTE_PROJECTS = "projects"

private data class NavDestinationItem(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
fun MainAppScaffold(
  currentUserId: String,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val viewModel: SimuKabelViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        SimuKabelViewModel(FirestoreRepository(db), currentUserId)
      }
    },
  )

  val workbenchState by viewModel.workbench.collectAsStateWithLifecycle()
  val savedCircuitsState by viewModel.savedCircuits.collectAsStateWithLifecycle()
  val labProgressState by viewModel.labProgress.collectAsStateWithLifecycle()

  val snackMsg = workbenchState.snackbarMessage
  LaunchedEffect(snackMsg) {
    if (snackMsg != null) {
      snackbarHostState.showSnackbar(snackMsg)
      viewModel.consumeSnackbar()
    }
  }

  val destinations = remember {
    listOf(
      NavDestinationItem(ROUTE_WORKBENCH, "Meja Kerja", Icons.Filled.Build, "nav_workbench"),
      NavDestinationItem(ROUTE_LABS, "Praktikum", Icons.Filled.School, "nav_labs"),
      NavDestinationItem(ROUTE_PROJECTS, "Proyek", Icons.Filled.FolderSpecial, "nav_projects"),
    )
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_WORKBENCH

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(ROUTE_WORKBENCH) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = SlatePanel) {
            destinations.forEach { item ->
              NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = { navigateToTab(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(containerColor = SlatePanel) {
            destinations.forEach { item ->
              NavigationRailItem(
                selected = currentRoute == item.route,
                onClick = { navigateToTab(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_WORKBENCH,
          ) {
            composable(ROUTE_WORKBENCH) {
              WorkbenchScreen(
                uiState = workbenchState,
                viewModel = viewModel,
              )
            }
            composable(ROUTE_LABS) {
              BackHandler { navigateToTab(ROUTE_WORKBENCH) }
              LabsScreen(
                progressState = labProgressState,
                onStartChallenge = { lab ->
                  viewModel.loadLab(lab, withSolution = false)
                  navigateToTab(ROUTE_WORKBENCH)
                },
                onOpenSolution = { lab ->
                  viewModel.loadLab(lab, withSolution = true)
                  navigateToTab(ROUTE_WORKBENCH)
                },
              )
            }
            composable(ROUTE_PROJECTS) {
              BackHandler { navigateToTab(ROUTE_WORKBENCH) }
              val firebaseUser = Firebase.auth.currentUser
              ProjectsScreen(
                userDisplayName = firebaseUser?.displayName,
                userEmail = firebaseUser?.email,
                circuitsState = savedCircuitsState,
                onOpenCircuit = { doc ->
                  viewModel.loadSavedCircuit(doc)
                  navigateToTab(ROUTE_WORKBENCH)
                },
                onDeleteCircuit = viewModel::deleteSavedCircuit,
                onCreateBlankSandbox = {
                  viewModel.createBlankSandbox()
                  navigateToTab(ROUTE_WORKBENCH)
                },
                onSignOut = {
                  signOutUser(credentialManager, scope)
                },
              )
            }
          }
        }
      }
    }
  }
}
