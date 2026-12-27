package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.HouseInteriorScreen
import com.example.ui.screens.IslandScreen
import com.example.ui.screens.SelfCareScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.theme.PixelIslandTheme
import com.example.viewmodel.PixelIslandViewModel

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    ISLAND("Island", Icons.Rounded.Landscape, Icons.Outlined.Landscape, "nav_island"),
    STUDIO("Studio", Icons.Rounded.Brush, Icons.Outlined.Brush, "nav_studio"),
    PEOPLE("People", Icons.Rounded.People, Icons.Outlined.People, "nav_people"),
    CARE("Care", Icons.Rounded.VolunteerActivism, Icons.Outlined.VolunteerActivism, "nav_care"),
    SETTINGS("More", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PixelIslandViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            PixelIslandTheme(
                darkModeSetting = settings.darkModeSetting,
                highContrast = settings.highContrast,
                reducedMotion = settings.reducedMotion,
                textScale = settings.textScale
            ) {
                PixelIslandApp(vm)
            }
        }
    }
}

@Composable
private fun PixelIslandApp(vm: PixelIslandViewModel) {
    val isReady by vm.isReady.collectAsStateWithLifecycle()
    val activeHouseId by vm.activeHouseId.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(MainTab.ISLAND) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && activeHouseId == null) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    vm.openHouse(null)
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (!isReady) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                return@Scaffold
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && activeHouseId == null) {
                    NavigationRail {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    vm.openHouse(null)
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val houseId = activeHouseId
                    if (houseId != null) {
                        HouseInteriorScreen(
                            vm = vm,
                            buildingId = houseId,
                            onBack = { vm.openHouse(null) }
                        )
                    } else {
                        when (currentTab) {
                            MainTab.ISLAND -> IslandScreen(
                                vm = vm,
                                onEnterHouse = { vm.openHouse(it) },
                                onJumpToCharacters = { currentTab = MainTab.PEOPLE },
                                onJumpToModes = { currentTab = MainTab.CARE }
                            )
                            MainTab.STUDIO -> StudioHubScreen(vm = vm)
                            MainTab.PEOPLE -> CharactersScreen(vm = vm)
                            MainTab.CARE -> SelfCareScreen(vm = vm)
                            MainTab.SETTINGS -> SettingsScreen(vm = vm)
                        }
                    }
                }
            }
        }
    }
}
