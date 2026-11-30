package com.polyznasilovante.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.polyznasilovante.app.feature.about.AboutScreen
import com.polyznasilovante.app.feature.appearance.AppearanceScreen
import com.polyznasilovante.app.feature.backup.BackupScreen
import com.polyznasilovante.app.feature.explorer.ExplorerScreen
import com.polyznasilovante.app.feature.macros.MacrosScreen
import com.polyznasilovante.app.feature.privacy.PrivacyScreen
import com.polyznasilovante.app.feature.writing.WritingScreen
import com.polyznasilovante.app.feature.home.HomeScreen
import com.polyznasilovante.app.feature.layouts.LayoutEditorScreen
import com.polyznasilovante.app.feature.layouts.LayoutsScreen
import com.polyznasilovante.app.feature.tabs.TabsScreen
import com.polyznasilovante.app.feature.themes.ThemeEditorScreen
import com.polyznasilovante.app.feature.themes.ThemesScreen

@Composable
fun PolyNavHost() {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(navController = nav, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onAppearance = { nav.navigate(AppearanceRoute) },
                onThemes = { nav.navigate(ThemesRoute) },
                onTabs = { nav.navigate(TabsRoute) },
                onLayouts = { nav.navigate(LayoutsRoute) },
                onWriting = { nav.navigate(WritingRoute) },
                onPrivacy = { nav.navigate(PrivacyRoute) },
                onMacros = { nav.navigate(MacrosRoute) },
                onExplorer = { nav.navigate(ExplorerRoute) },
                onBackup = { nav.navigate(BackupRoute) },
                onAbout = { nav.navigate(AboutRoute) },
            )
        }
        composable<AppearanceRoute> { AppearanceScreen(onBack = back) }
        composable<ThemesRoute> {
            ThemesScreen(
                onBack = back,
                onEdit = { id -> nav.navigate(ThemeEditorRoute(themeId = id)) },
                onDuplicate = { id -> nav.navigate(ThemeEditorRoute(baseId = id)) },
            )
        }
        composable<ThemeEditorRoute> { ThemeEditorScreen(onBack = back) }
        composable<TabsRoute> { TabsScreen(onBack = back) }
        composable<LayoutsRoute> { LayoutsScreen(onBack = back, onEdit = { id -> nav.navigate(LayoutEditorRoute(id)) }) }
        composable<LayoutEditorRoute> { LayoutEditorScreen(onBack = back) }
        composable<WritingRoute> { WritingScreen(onBack = back) }
        composable<PrivacyRoute> { PrivacyScreen(onBack = back) }
        composable<MacrosRoute> { MacrosScreen(onBack = back) }
        composable<ExplorerRoute> { ExplorerScreen(onBack = back) }
        composable<BackupRoute> { BackupScreen(onBack = back) }
        composable<AboutRoute> { AboutScreen(onBack = back) }
    }
}
