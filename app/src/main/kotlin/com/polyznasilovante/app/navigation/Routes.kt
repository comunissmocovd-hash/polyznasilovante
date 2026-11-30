package com.polyznasilovante.app.navigation

import kotlinx.serialization.Serializable

/** Rutas tipadas del hub. */
@Serializable object HomeRoute
@Serializable object AppearanceRoute
@Serializable object ThemesRoute

/** Editar el tema [themeId]; si es nulo, crear uno nuevo a partir de [baseId]. */
@Serializable data class ThemeEditorRoute(val themeId: String? = null, val baseId: String? = null)

@Serializable object TabsRoute
@Serializable object LayoutsRoute
@Serializable data class LayoutEditorRoute(val layoutId: String)
@Serializable object WritingRoute
@Serializable object PrivacyRoute
@Serializable object MacrosRoute
@Serializable object ExplorerRoute
@Serializable object BackupRoute
@Serializable object AboutRoute
