package com.yujin.record.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yujin.record.presentation.about.AboutRoute
import com.yujin.record.presentation.calendar.CalendarRoute
import com.yujin.record.presentation.reviewdetail.ReviewDetailRoute
import com.yujin.record.presentation.reviewform.ReviewFormRoute
import com.yujin.record.presentation.settings.SettingsRoute

@Composable
fun RecordNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: RecordRoute = RecordRoute.Calendar,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable<RecordRoute.Calendar> {
            CalendarRoute(
                onNavigateToCreate = { createdDate ->
                    navController.navigate(RecordRoute.ReviewForm(createdDate = createdDate))
                },
                onNavigateToDetail = { id ->
                    navController.navigate(RecordRoute.ReviewDetail(id))
                },
                onNavigateToSettings = {
                    navController.navigate(RecordRoute.Settings)
                },
            )
        }

        composable<RecordRoute.Settings> {
            SettingsRoute(
                onBackClick = navController::popBackStack,
                onNavigateToAbout = {
                    navController.navigate(RecordRoute.About)
                },
            )
        }

        composable<RecordRoute.About> {
            AboutRoute(
                onBackClick = navController::popBackStack,
            )
        }

        composable<RecordRoute.ReviewForm> {
            ReviewFormRoute(
                onBackClick = navController::popBackStack,
                onNavigateToDetail = { id ->
                    navController.navigate(RecordRoute.ReviewDetail(id)) {
                        popUpTo(RecordRoute.Calendar) {
                            inclusive = false
                        }
                    }
                },
            )
        }

        composable<RecordRoute.ReviewDetail> {
            ReviewDetailRoute(
                onEditClick = { id ->
                    navController.navigate(RecordRoute.ReviewForm(reviewId = id))
                },
                onBackClick = navController::popBackStack,
                onDelete = {
                    navController.navigate(RecordRoute.Calendar) {
                        popUpTo(RecordRoute.Calendar) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

