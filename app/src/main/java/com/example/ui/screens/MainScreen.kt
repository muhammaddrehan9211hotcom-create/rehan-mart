package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.RehanMartViewModel

@Composable
fun MainScreen(
    viewModel: RehanMartViewModel,
    onNavigateDetail: (Int) -> Unit,
    onNavigateCheckout: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    val cartProducts by viewModel.cartProducts.collectAsState()
    val badgeCount = cartProducts.sumOf { it.second }

    val navItems = listOf(
        NavigationItem(
            title = "Home",
            selectedIcon = Icons.Default.Home,
            unselectedIcon = Icons.Outlined.Home
        ),
        NavigationItem(
            title = "Wishlist",
            selectedIcon = Icons.Default.Favorite,
            unselectedIcon = Icons.Outlined.FavoriteBorder
        ),
        NavigationItem(
            title = "Cart",
            selectedIcon = Icons.Default.ShoppingCart,
            unselectedIcon = Icons.Outlined.ShoppingCart,
            hasBadge = badgeCount > 0,
            badgeCount = badgeCount
        ),
        NavigationItem(
            title = "Profile",
            selectedIcon = Icons.Default.Person,
            unselectedIcon = Icons.Outlined.Person
        )
    )

    Row(modifier = Modifier.fillMaxSize()) {
        // Dynamic Side Navigation Rail for tablets / landscape
        if (isWideScreen) {
            NavigationRail(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.statusBars),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                navItems.forEachIndexed { index, item ->
                    NavigationRailItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            NavigationIconWithBadge(item = item)
                        },
                        label = { Text(item.title) }
                    )
                }
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        navItems.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    NavigationIconWithBadge(item = item)
                                },
                                label = { Text(item.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> HomeScreen(viewModel = viewModel, onProductClick = onNavigateDetail)
                    1 -> WishlistScreen(viewModel = viewModel, onProductClick = onNavigateDetail)
                    2 -> CartScreen(viewModel = viewModel, onCheckoutClick = onNavigateCheckout, onProductClick = onNavigateDetail)
                    3 -> ProfileScreen(
                        viewModel = viewModel,
                        onLogout = onLogout,
                        onNavigateAdmin = onNavigateAdmin
                    )
                }
            }
        }
    }
}

data class NavigationItem(
    val title: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val hasBadge: Boolean = false,
    val badgeCount: Int = 0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationIconWithBadge(item: NavigationItem) {
    if (item.hasBadge) {
        BadgedBox(
            badge = {
                Badge {
                    Text(text = item.badgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = item.selectedIcon,
                contentDescription = item.title
            )
        }
    } else {
        Icon(
            imageVector = item.unselectedIcon,
            contentDescription = item.title
        )
    }
}
