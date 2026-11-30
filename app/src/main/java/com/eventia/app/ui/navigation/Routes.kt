package com.eventia.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login?back={back}&expired={expired}"
    const val REGISTER = "register?back={back}"
    const val EXPLORE = "explore"
    const val MAP = "map"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val EVENT = "event/{eventId}"
    const val VENUE = "venue/{venueId}"

    /** back = true: al terminar se vuelve a la pantalla anterior (p. ej. al detalle del evento). */
    fun login(back: Boolean = false, expired: Boolean = false) = "login?back=$back&expired=$expired"
    fun register(back: Boolean) = "register?back=$back"
    fun event(id: Long) = "event/$id"
    fun venue(id: Long) = "venue/$id"
}

/** Los cuatro destinos de la barra inferior (sección 5). */
enum class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    EXPLORE(Routes.EXPLORE, "Explorar", Icons.Filled.Explore, Icons.Outlined.Explore),
    MAP(Routes.MAP, "Mapa", Icons.Filled.Map, Icons.Outlined.Map),
    FAVORITES(Routes.FAVORITES, "Favoritos", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    PROFILE(Routes.PROFILE, "Perfil", Icons.Filled.Person, Icons.Outlined.Person),
}
