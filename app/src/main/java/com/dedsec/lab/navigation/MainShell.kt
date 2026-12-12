package com.dedsec.lab.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dedsec.lab.R
import com.dedsec.lab.core.audit.AuditScreen
import com.dedsec.lab.core.auth.AuthorizationScreen
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.GlitchText
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.HexGridBackground
import com.dedsec.lab.core.design.MatrixRain
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.PulseDot
import com.dedsec.lab.core.design.ScanlineOverlay
import com.dedsec.lab.core.design.Surface
import com.dedsec.lab.core.design.VoidBlack
import com.dedsec.lab.feature.command.DashboardScreen
import com.dedsec.lab.feature.command.MissionScreen
import com.dedsec.lab.feature.command.NewsScreen
import com.dedsec.lab.feature.nethack.NetHackScreen
import com.dedsec.lab.feature.phishguard.PhishGuardScreen
import com.dedsec.lab.feature.profiler.ProfilerScreen
import com.dedsec.lab.feature.watchtower.WatchTowerScreen
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val AUTHORIZATION = "authorization"
    const val PROFILER = "profiler"
    const val NETHACK = "nethack"
    const val WATCHTOWER = "watchtower"
    const val PHISHGUARD = "phishguard"
    const val AUDIT = "audit"
    const val MISSIONS = "missions"
    const val NEWS = "news"
}

private data class NavItem(
    val route: String,
    val label: String,
    val code: String,
    val icon: ImageVector
)

private val navigation = listOf(
    NavItem(Routes.DASHBOARD, "COMMAND CENTER", "00", Icons.Outlined.Dashboard),
    NavItem(Routes.AUTHORIZATION, "AUTHORIZATION", "A0", Icons.Outlined.Key),
    NavItem(Routes.PROFILER, "THE PROFILER", "01", Icons.Outlined.Search),
    NavItem(Routes.NETHACK, "NETHACK", "02", Icons.Outlined.Wifi),
    NavItem(Routes.WATCHTOWER, "WATCHTOWER", "03", Icons.Outlined.Videocam),
    NavItem(Routes.PHISHGUARD, "PHISHGUARD", "04", Icons.Outlined.Email),
    NavItem(Routes.AUDIT, "AUDIT CHAIN", "A1", Icons.Outlined.ReceiptLong),
    NavItem(Routes.MISSIONS, "MISSION CONTROL", "05", Icons.Outlined.Flag),
    NavItem(Routes.NEWS, "SIGNAL FEED", "06", Icons.Outlined.Article)
)

@Composable
fun MainShell() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.DASHBOARD
    val current = navigation.firstOrNull { it.route == currentRoute } ?: navigation.first()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                currentRoute = currentRoute,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    if (route != currentRoute) navController.navigate(route) {
                        popUpTo(Routes.DASHBOARD) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) {
        Box(Modifier.fillMaxSize().background(VoidBlack)) {
            MatrixRain(Modifier.fillMaxSize(), alpha = 0.10f, columnsCount = 60)
            HexGridBackground(Modifier.fillMaxSize(), alpha = 0.04f)
            ScanlineOverlay(Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                TopBar(
                    title = current.label,
                    code = current.code,
                    onMenu = { scope.launch { drawerState.open() } }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    enterTransition = {
                        fadeIn(tween(240)) + slideInHorizontally(tween(320)) { it / 14 }
                    },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = {
                        fadeIn(tween(240)) + slideInHorizontally(tween(320)) { -it / 14 }
                    },
                    popExitTransition = {
                        fadeOut(tween(140)) + slideOutHorizontally(tween(260)) { it / 14 }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(navController)
                    }
                    composable(Routes.AUTHORIZATION) {
                        AuthorizationScreen()
                    }
                    composable(Routes.PROFILER) {
                        ProfilerScreen(
                            onPivot = { host ->
                                navController.navigate(Routes.NETHACK)
                            }
                        )
                    }
                    composable(Routes.NETHACK) {
                        NetHackScreen()
                    }
                    composable(Routes.WATCHTOWER) {
                        WatchTowerScreen()
                    }
                    composable(Routes.PHISHGUARD) {
                        PhishGuardScreen()
                    }
                    composable(Routes.AUDIT) {
                        AuditScreen()
                    }
                    composable(Routes.MISSIONS) {
                        MissionScreen(navController)
                    }
                    composable(Routes.NEWS) {
                        NewsScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(title: String, code: String, onMenu: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Outlined.Menu, contentDescription = "Menu", tint = DedSecYellow)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "WD // $code",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseDot()
                Spacer(Modifier.width(6.dp))
                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(DedSecYellow)
                .padding(horizontal = 12.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "AUTHORIZED LAB USE ONLY",
                style = MaterialTheme.typography.labelSmall,
                color = VoidBlack,
                fontWeight = FontWeight.Bold
            )
            Text(
                "SIGNED AUDIT · ED25519",
                style = MaterialTheme.typography.labelSmall,
                color = VoidBlack
            )
        }
    }
}

@Composable
private fun DrawerContent(currentRoute: String, onNavigate: (String) -> Unit) {
    ModalDrawerSheet(
        modifier = Modifier.width(318.dp).fillMaxHeight(),
        drawerContainerColor = Surface,
        drawerShape = CutCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(DedSecYellow))
                    Spacer(Modifier.width(8.dp))
                    Text("CTOS:MOBILE", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
                Spacer(Modifier.height(10.dp))
                Image(
                    painter = painterResource(R.drawable.wd_logo),
                    contentDescription = "WD logo",
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(6.dp))
                GlitchText(
                    "WD",
                    style = MaterialTheme.typography.displayMedium,
                    color = DedSecYellow
                )
                Text("LAB // v1.0.0", style = MaterialTheme.typography.labelMedium, color = Muted)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(DedSecYellow)
                        .padding(10.dp)
                ) {
                    Text("⚠", color = VoidBlack, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "AUTHORIZED LAB USE ONLY",
                            style = MaterialTheme.typography.labelMedium,
                            color = VoidBlack,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Target consent is cryptographically enforced.",
                            style = MaterialTheme.typography.labelSmall,
                            color = VoidBlack.copy(alpha = 0.75f)
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp)
            ) {
                navigation.forEach { item ->
                    val selected = item.route == currentRoute
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (selected) DedSecYellow.copy(alpha = 0.10f) else Color.Transparent)
                            .clickable { onNavigate(item.route) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(if (selected) DedSecYellow else Hairline)
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            item.icon,
                            contentDescription = null,
                            tint = if (selected) DedSecYellow else Muted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            item.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) DedSecYellow else Dim
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else Muted
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
            Column(Modifier.padding(20.dp)) {
                Text("AUDIT CHAIN ACTIVE", style = MaterialTheme.typography.labelMedium, color = DedSecYellow)
                Spacer(Modifier.height(4.dp))
                Text("SHA-256 hash links + Ed25519 signatures", style = MaterialTheme.typography.labelSmall, color = Dim)
                Spacer(Modifier.height(8.dp))
                Text("AES-256-GCM · ANDROID KEYSTORE", style = MaterialTheme.typography.labelSmall, color = Dim)
            }
        }
    }
}
