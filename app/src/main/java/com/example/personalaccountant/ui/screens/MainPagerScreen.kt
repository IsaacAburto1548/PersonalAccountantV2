package com.example.personalaccountant.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.personalaccountant.ui.components.BottomNavigationBar
import com.example.personalaccountant.ui.viewmodel.DashboardViewModel
import com.example.personalaccountant.ui.viewmodel.FixedTransactionViewModel
import com.example.personalaccountant.ui.viewmodel.TransactionViewModel
import com.example.personalaccountant.ui.viewmodel.DebtsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(
    navController: NavController,
    initialPage: Int = 0
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { 5 }
    )
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            val currentRoute = when (pagerState.currentPage) {
                0 -> "dashboard"
                1 -> "fixed_payments"
                2 -> "transaction_history"
                3 -> "debts"
                4 -> "tools"
                else -> "dashboard"
            }
            BottomNavigationBar(
                navController = navController,
                currentRoute = currentRoute,
                onNavigate = { route ->
                    val targetPage = when (route) {
                        "dashboard" -> 0
                        "fixed_payments" -> 1
                        "transaction_history" -> 2
                        "debts" -> 3
                        "tools" -> 4
                        else -> 0
                    }
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(targetPage)
                    }
                }
            )
        }
    ) { _ ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> {
                    val viewModel: DashboardViewModel = hiltViewModel()
                    val debtsViewModel: DebtsViewModel = hiltViewModel()
                    DashboardScreen(navController, viewModel, debtsViewModel)
                }
                1 -> {
                    val viewModel: FixedTransactionViewModel = hiltViewModel()
                    FixedPaymentsScreen(navController, viewModel)
                }
                2 -> {
                    val viewModel: TransactionViewModel = hiltViewModel()
                    TransactionHistoryScreen(navController, viewModel)
                }
                3 -> {
                    val viewModel: DebtsViewModel = hiltViewModel()
                    DebtsScreen(viewModel)
                }
                4 -> {
                    ToolsScreen()
                }
            }
        }
    }
}
