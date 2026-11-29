package com.majek.hazmny.navigation

import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.memoize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

object Routes {
    const val Dashboard = "dashboard"
    const val MonthSetup = "month_setup"
    const val Envelopes = "envelopes"
    const val EnvelopeDetail = "envelope_detail"
    const val Online = "online"
    const val Installments = "installments"
    const val Extra = "extra"
    const val History = "history"
    const val Settings = "settings"
}

@Composable
fun HazmnyNavHost() {
    val navController = rememberNavController()

    Surface {
        NavHost(navController, startDestination = Routes.Dashboard) {
            composable(Routes.Dashboard) {
                Text(text = "الشاشة الرئيسية - قيد التطوير")
            }
            composable(Routes.MonthSetup) {
                Text(text = "إعداد الشهر - قيد التطوير")
            }
            composable(Routes.Envelopes) {
                Text(text = "الظروف - قيد التطوير")
            }
            composable(Routes.EnvelopeDetail) {
                Text(text = "تفاصيل الظرف - قيد التطوير")
            }
            composable(Routes.Online) {
                Text(text = "الأون لاين - قيد التطوير")
            }
            composable(Routes.Installments) {
                Text(text = "الأقساط - قيد التطوير")
            }
            composable(Routes.Extra) {
                Text(text = "المصاريف الإضافية - قيد التطوير")
            }
            composable(Routes.History) {
                Text(text = "التاريخ - قيد التطوير")
            }
            composable(Routes.Settings) {
                Text(text = "الإعدادات - قيد التطوير")
            }
        }
    }
}