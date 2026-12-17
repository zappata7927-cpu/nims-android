package ir.nursing.nims.student.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.nursing.nims.student.R
import ir.nursing.nims.student.ui.auth.LoginScreen
import ir.nursing.nims.student.ui.home.HomeScreen
import ir.nursing.nims.student.ui.logbook.LogbookDetailScreen
import ir.nursing.nims.student.ui.logbook.LogbookFormScreen
import ir.nursing.nims.student.ui.logbook.LogbookListScreen
import ir.nursing.nims.student.ui.messages.MessagesScreen
import ir.nursing.nims.student.ui.reports.PerformanceScreen
import ir.nursing.nims.student.ui.sessions.SessionsDetailScreen
import ir.nursing.nims.student.ui.sessions.SessionsScreen
import ir.nursing.nims.student.ui.settings.SettingsScreen
import ir.nursing.nims.student.ui.skills.SkillsScreen
import ir.nursing.nims.student.ui.theme.NimsTheme

/**
 * رابط ورود اپ: تم + گراف ناوبری.
 * MainActivity فقط کافی است این تابع را صدا بزند.
 */
@Composable
fun NimsApp(modifier: Modifier = Modifier) {
    NimsTheme {
        NimsNavGraph(modifier = modifier)
    }
}

/**
 * گراف ناوبری اصلی اپ «کارآموزیار».
 *
 * نکات:
 * - چیدمان RTL در ریشه این گراف تامین می‌شود (مطابق سند طراحی، §۵).
 * - مقصد شروع بر اساس وضعیت ورود کاربر (AuthRepository.isLoggedIn) تعیین می‌شود.
 * - مسیرهای logbooks / logbook_form / logbook_detail / skills / messages / performance /
 *   settings با میزبان‌های واقعی [RouteHosts.kt] پیاده شده‌اند؛ ایجنت موازی می‌تواند
 *   صفحه‌های اختصاصی خودش (ui.logbook.LogbookFormScreen، ui.skills.SkillsScreen و …)
 *   را جایگزین همین میزبان‌ها کند.
 * - اگر نشست در حین استفاده باطل شود (خروج یا انقضای توکن)، کاربر به صفحه ورود بازمی‌گردد.
 */
@Composable
fun NimsNavGraph(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
) {
    val viewModel: NimsNavGraphViewModel = hiltViewModel()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when (isLoggedIn) {
            null -> NimsLaunchLoading(modifier = modifier)
            else -> NimsDestinations(
                navController = navController,
                modifier = modifier,
                startLoggedIn = isLoggedIn == true,
            )
        }
    }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn == false) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentRoute != null && currentRoute != Screen.Login.route) {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }
}

@Composable
private fun NimsDestinations(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startLoggedIn: Boolean,
) {
    val startDestination = if (startLoggedIn) Screen.Home.route else Screen.Login.route
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoggedIn = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onOpenSessions = { navController.navigate(Screen.Sessions.route) { launchSingleTop = true } },
                onOpenLogbooks = { navController.navigate(Screen.Logbooks.route) { launchSingleTop = true } },
                onOpenSkills = { navController.navigate(Screen.Skills.route) { launchSingleTop = true } },
                onOpenMessages = { navController.navigate(Screen.Messages.route) { launchSingleTop = true } },
                onOpenPerformance = { navController.navigate(Screen.Performance.route) { launchSingleTop = true } },
                onOpenSchedule = { navController.navigate(Screen.Sessions.route) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Screen.Settings.route) { launchSingleTop = true } },
            )
        }

        composable(Screen.Sessions.route) {
            SessionsScreen(
                onBack = { navController.popBackStack() },
                onOpenSession = { sessionId ->
                    navController.navigate(Screen.SessionDetail.create(sessionId))
                },
            )
        }

        composable(
            route = Screen.SessionDetail.route,
            arguments = listOf(navArgument(Screen.SessionDetail.ARG_SESSION_ID) { type = NavType.StringType }),
        ) {
            SessionsDetailScreen(
                onBack = { navController.popBackStack() },
                onCreateLogbook = { sessionId ->
                    navController.navigate(Screen.SessionLogbookNew.create(sessionId))
                },
                onOpenLogbook = { logbookId ->
                    navController.navigate(Screen.LogbookDetail.create(logbookId))
                },
            )
        }

        composable(Screen.Logbooks.route) {
            LogbookListScreen(
                onOpenLogbook = { logbookId ->
                    navController.navigate(Screen.LogbookDetail.create(logbookId))
                },
                onNewLogbook = { _ ->
                    navController.navigate(Screen.LogbookForm.create(Screen.LogbookForm.NEW))
                },
            )
        }

        composable(
            route = Screen.LogbookForm.route,
            arguments = listOf(navArgument(Screen.LogbookForm.ARG_LOGBOOK_ID) { type = NavType.StringType }),
        ) { entry ->
            val rawId = entry.arguments?.getString(Screen.LogbookForm.ARG_LOGBOOK_ID)
            LogbookFormScreen(
                sessionId = null,
                logbookId = if (rawId == Screen.LogbookForm.NEW) null else rawId,
                onDone = {
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = Screen.LogbookDetail.route,
            arguments = listOf(navArgument(Screen.LogbookDetail.ARG_LOGBOOK_ID) { type = NavType.StringType }),
        ) { entry ->
            LogbookDetailScreen(
                logbookId = entry.arguments?.getString(Screen.LogbookDetail.ARG_LOGBOOK_ID).orEmpty(),
                onEdit = { logbookId ->
                    navController.navigate(Screen.LogbookForm.create(logbookId))
                },
            )
        }

        composable(Screen.Skills.route) {
            SkillsScreen()
        }

        composable(Screen.Messages.route) {
            MessagesScreen()
        }

        composable(Screen.Performance.route) {
            PerformanceScreen()
        }

        composable(Screen.Settings.route) {
            // خروج از حساب از طریق جریان isLoggedIn در [NimsNavGraph] مدیریت می‌شود.
            SettingsScreen()
        }

        composable(
            route = Screen.SessionLogbookNew.route,
            arguments = listOf(navArgument(Screen.SessionLogbookNew.ARG_SESSION_ID) { type = NavType.StringType }),
        ) { entry ->
            LogbookFormScreen(
                sessionId = entry.arguments?.getString(Screen.SessionLogbookNew.ARG_SESSION_ID),
                logbookId = null,
                onDone = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun NimsLaunchLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            CircularProgressIndicator()
        }
    }
}
