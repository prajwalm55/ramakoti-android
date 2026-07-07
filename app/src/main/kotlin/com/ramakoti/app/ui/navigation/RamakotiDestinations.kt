package com.ramakoti.app.ui.navigation

/**
 * Central catalog of navigation routes.
 *
 * Kept as string constants rather than sealed data objects to avoid the extra
 * Kotlin serialization glue for such a small graph.
 */
object RamakotiDestinations {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val HISTORY = "history"
    const val STATISTICS = "statistics"
    const val GOALS = "goals"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

/** Bottom navigation tabs that are always reachable. */
enum class BottomTab(val route: String) {
    HOME(RamakotiDestinations.HOME),
    HISTORY(RamakotiDestinations.HISTORY),
    STATISTICS(RamakotiDestinations.STATISTICS),
    GOALS(RamakotiDestinations.GOALS),
    SETTINGS(RamakotiDestinations.SETTINGS)
}
