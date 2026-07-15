package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.AppDatabase
import com.example.data.RehanMartRepository
import com.example.ui.screens.*
import com.example.ui.theme.RehanMartTheme
import com.example.ui.viewmodel.RehanMartViewModel
import com.example.ui.viewmodel.RehanMartViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Local SQLite Database and seeding repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = RehanMartRepository(database)
        val factory = RehanMartViewModelFactory(application, repository)
        val viewModel = ViewModelProvider(this, factory)[RehanMartViewModel::class.java]

        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()

            RehanMartTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "splash"
                    ) {
                        // 1. Splash Screen Router
                        composable("splash") {
                            SplashScreen(viewModel = viewModel) {
                                val user = viewModel.currentUser.value
                                if (user != null) {
                                    if (user.isAdmin) {
                                        navController.navigate("admin_dashboard") {
                                            popUpTo("splash") { inclusive = true }
                                        }
                                    } else {
                                        navController.navigate("main") {
                                            popUpTo("splash") { inclusive = true }
                                        }
                                    }
                                } else {
                                    navController.navigate("auth") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            }
                        }

                        // 2. Auth Login & Register Screen
                        composable("auth") {
                            AuthScreen(
                                viewModel = viewModel,
                                onNavigateHome = {
                                    navController.navigate("main") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                },
                                onNavigateAdmin = {
                                    navController.navigate("admin_dashboard") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 3. Responsive Main Shopping Hub (Home, Wishlist, Cart, Profile)
                        composable("main") {
                            MainScreen(
                                viewModel = viewModel,
                                onNavigateDetail = { productId ->
                                    navController.navigate("product_detail/$productId")
                                },
                                onNavigateCheckout = {
                                    navController.navigate("checkout")
                                },
                                onNavigateAdmin = {
                                    navController.navigate("admin_dashboard")
                                },
                                onLogout = {
                                    navController.navigate("auth") {
                                        popUpTo("main") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 4. Product Details
                        composable("product_detail/{productId}") { backStackEntry ->
                            val productId = backStackEntry.arguments?.getString("productId")?.toIntOrNull() ?: 0
                            ProductDetailScreen(
                                productId = productId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 5. Checkout
                        composable("checkout") {
                            CheckoutScreen(
                                viewModel = viewModel,
                                onOrderPlacedSuccess = {
                                    // Successfully checked out, clear cart and pop back to shopping main hub
                                    navController.navigate("main") {
                                        popUpTo("main") { inclusive = false }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 6. Admin Panel Control Dashboard
                        composable("admin_dashboard") {
                            AdminDashboardScreen(
                                viewModel = viewModel,
                                onBack = {
                                    val user = viewModel.currentUser.value
                                    if (user?.isAdmin == true) {
                                        // Logging out admin on escape to safety
                                        viewModel.logout()
                                        navController.navigate("auth") {
                                            popUpTo("admin_dashboard") { inclusive = true }
                                        }
                                    } else {
                                        // If client was browsing demo admin mode, pop back to customer hub
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
