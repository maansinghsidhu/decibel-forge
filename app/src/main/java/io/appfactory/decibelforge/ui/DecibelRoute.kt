package io.appfactory.decibelforge.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.decibelforge.R

enum class DecibelRoute(val route: String, val label: String, val icon: ImageVector, val testTag: String) {
    METER("meter", "Meter", Icons.Outlined.GraphicEq, "nav_meter"),
    RTA("rta", "RTA", Icons.Outlined.Equalizer, "nav_rta"),
    LOGS("logs", "Logs", Icons.Outlined.History, "nav_logs"),
    ROOM("room", "Room", Icons.Outlined.MeetingRoom, "nav_room"),
    SETTINGS("settings", "Setup", Icons.Outlined.Tune, "nav_settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                METER -> R.string.nav_meter
                RTA -> R.string.nav_rta
                LOGS -> R.string.nav_logs
                ROOM -> R.string.nav_room
                SETTINGS -> R.string.nav_settings
            }
}

object DecibelSubRoutes {
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
}

data class RouteRequest(val id: Long, val route: String)
