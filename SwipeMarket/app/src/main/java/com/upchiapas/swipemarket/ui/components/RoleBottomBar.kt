package com.upchiapas.swipemarket.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.upchiapas.swipemarket.model.auth.UserRole
import com.upchiapas.swipemarket.ui.theme.*

data class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Barra inferior fija de 4 destinos según el rol (Documentación técnica págs. 2 y 17):
 * - Cliente: Swipe, Marketplace, Chat, Perfil
 * - Vendedor: Catálogo, Mensajes, Tratos, Perfil
 * - Administrador: Pendientes, Reportes, Cuentas, Ajustes
 */
@Composable
fun RoleBottomBar(
    role: UserRole,
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    val items = when (role) {
        UserRole.CLIENT -> listOf(
            BottomNavDestination("swipe_categories", "Swipe", Icons.Filled.Style),
            BottomNavDestination("marketplace", "Marketplace", Icons.Filled.Storefront),
            BottomNavDestination("conversations", "Chat", Icons.Filled.ChatBubbleOutline),
            BottomNavDestination("profile", "Perfil", Icons.Filled.PersonOutline),
        )
        UserRole.SELLER -> listOf(
            BottomNavDestination("seller_catalog", "Catálogo", Icons.Filled.Inventory2),
            BottomNavDestination("conversations", "Mensajes", Icons.Filled.ChatBubbleOutline),
            BottomNavDestination("deals", "Tratos", Icons.Filled.Handshake),
            BottomNavDestination("profile", "Perfil", Icons.Filled.PersonOutline),
        )
        UserRole.ADMIN -> listOf(
            BottomNavDestination("admin_dashboard", "Pendientes", Icons.Filled.PendingActions),
            BottomNavDestination("admin_reports", "Reportes", Icons.Filled.Flag),
            BottomNavDestination("admin_users", "Cuentas", Icons.Filled.ManageAccounts),
            BottomNavDestination("profile", "Ajustes", Icons.Filled.AdminPanelSettings),
        )
    }

    Column {
        HorizontalDivider(color = BorderLight, thickness = 1.dp)
        NavigationBar(
            containerColor = SurfaceWhite,
            contentColor = NavyPrimary,
            tonalElevation = 0.dp,
        ) {
            items.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { if (!selected) onNavigate(dest.route) },
                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                    label = {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentBlue,
                        selectedTextColor = AccentBlue,
                        indicatorColor = AccentBlue.copy(alpha = 0.12f),
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                    ),
                )
            }
        }
    }
}
