/* AI Assistance Disclosure: OpenAI, ChatGPT (GPT-6), 2026-11-29.
 * Scope: Style the role chooser consistently with the app; retain role checks and navigation.
 */
package com.turing.campsite.ui.screens.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.auth.LocalCurrentUser
import com.turing.campsite.data.model.UserRole
import com.turing.campsite.navigation.Routes
import com.turing.campsite.navigation.switchView
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val IconBackground = Color(0xFFE8EFE3)
private val SecondaryText = Color(0xFF7A8079)

/** Select a view without changing accounts or granting any roles. */
@Composable
fun LoginScreen(navController: NavHostController) {
    val user = LocalCurrentUser.current
    Box(
        modifier = Modifier.fillMaxSize().background(PageBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 40.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = RoundedCornerShape(20.dp), color = IconBackground) {
                Icon(
                    imageVector = Icons.Outlined.Terrain,
                    contentDescription = null,
                    modifier = Modifier.padding(18.dp).size(40.dp),
                    tint = PrimaryColor
                )
            }
            Text(
                text = "Welcome to Campsite",
                color = PrimaryColor,
                fontSize = 28.sp,
                fontFamily = Fraunces,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Choose a view",
                    color = PrimaryColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "How would you like to get started?",
                    color = SecondaryText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
            if (user?.hasRole(UserRole.ADMIN) == true) {
                RoleCard(
                    title = "Admin view",
                    description = "Manage the community and review app activity.",
                    icon = Icons.Outlined.AdminPanelSettings,
                    onClick = { navController.switchView(Routes.ADMIN_HOME) }
                )
            }
            if (user?.hasRole(UserRole.ENTRANT) == true) {
                RoleCard(
                    title = "Entrant view",
                    description = "Explore campsites and join lotteries for your next stay.",
                    icon = Icons.Outlined.Explore,
                    onClick = { navController.switchView(Routes.ENTRANT_HOME) }
                )
            }
            if (user?.hasRole(UserRole.OWNER) == true) {
                RoleCard(
                    title = "Owner view",
                    description = "Manage your campsites, lotteries, and reservations.",
                    icon = Icons.Outlined.Terrain,
                    onClick = { navController.switchView(Routes.OWNER_HOME) }
                )
            }
            if (user != null && user.roles.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text(
                        text = "No views are enabled for your account.",
                        modifier = Modifier.padding(20.dp),
                        color = SecondaryText,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleCard(title: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        contentColor = PrimaryColor,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = IconBackground) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(12.dp).size(24.dp), tint = PrimaryColor)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(description, fontSize = 12.sp, lineHeight = 18.sp, color = SecondaryText)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}
