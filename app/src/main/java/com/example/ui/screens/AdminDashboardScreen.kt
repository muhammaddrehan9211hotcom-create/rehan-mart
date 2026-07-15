package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.Category
import com.example.data.Order
import com.example.data.Product
import com.example.ui.viewmodel.RehanMartViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: RehanMartViewModel,
    onBack: () -> Unit
) {
    // Admin View Modes: "products", "categories", "orders", "add_product", "edit_product"
    var currentSubView by remember { mutableStateOf("products") }
    var selectedProductForEdit by remember { mutableStateOf<Product?>(null) }

    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val orders by viewModel.allOrders.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("REHAN MART Admin", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Quick stats header
                    IconButton(onClick = { currentSubView = "products" }) {
                        Icon(Icons.Default.Inventory, "Products", tint = if (currentSubView == "products") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = { currentSubView = "categories" }) {
                        Icon(Icons.Default.Category, "Categories", tint = if (currentSubView == "categories") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = { currentSubView = "orders" }) {
                        Icon(Icons.Default.Assignment, "Orders", tint = if (currentSubView == "orders") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            if (currentSubView == "products") {
                FloatingActionButton(
                    onClick = {
                        selectedProductForEdit = null
                        currentSubView = "add_product"
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Upload New Product")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Sub-navigation tab indicators
            TabRow(
                selectedTabIndex = when (currentSubView) {
                    "products", "add_product", "edit_product" -> 0
                    "categories" -> 1
                    "orders" -> 2
                    else -> 0
                }
            ) {
                Tab(
                    selected = currentSubView == "products" || currentSubView == "add_product" || currentSubView == "edit_product",
                    onClick = { currentSubView = "products" },
                    text = { Text("Inventory", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = currentSubView == "categories",
                    onClick = { currentSubView = "categories" },
                    text = { Text("Categories", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = currentSubView == "orders",
                    onClick = { currentSubView = "orders" },
                    text = { Text("Orders (${orders.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }

            // Render subviews dynamically
            when (currentSubView) {
                "products" -> AdminInventoryView(
                    products = products,
                    onEdit = { prod ->
                        selectedProductForEdit = prod
                        currentSubView = "edit_product"
                    },
                    onDelete = { prod -> viewModel.deleteProduct(prod) }
                )
                "categories" -> AdminCategoriesView(
                    categories = categories,
                    onAddCategory = { name, icon -> viewModel.addCategory(name, icon) },
                    onDeleteCategory = { cat -> viewModel.deleteCategory(cat) }
                )
                "orders" -> AdminOrdersView(
                    orders = orders,
                    viewModel = viewModel
                )
                "add_product" -> AdminAddEditProductForm(
                    product = null,
                    categories = categories,
                    onSave = { name, desc, cat, price, discount, stock, img, featured ->
                        viewModel.addProduct(name, desc, cat, price, discount, stock, img, featured)
                        currentSubView = "products"
                    },
                    onCancel = { currentSubView = "products" }
                )
                "edit_product" -> selectedProductForEdit?.let { prod ->
                    AdminAddEditProductForm(
                        product = prod,
                        categories = categories,
                        onSave = { name, desc, cat, price, discount, stock, img, featured ->
                            viewModel.updateProduct(
                                prod.copy(
                                    name = name,
                                    description = desc,
                                    category = cat,
                                    price = price,
                                    discount = discount,
                                    stock = stock,
                                    imageUrl = img,
                                    isFeatured = featured
                                )
                            )
                            currentSubView = "products"
                        },
                        onCancel = { currentSubView = "products" }
                    )
                }
            }
        }
    }
}

// --- SUBVIEW: Inventory Manager ---
@Composable
fun AdminInventoryView(
    products: List<Product>,
    onEdit: (Product) -> Unit,
    onDelete: (Product) -> Unit
) {
    if (products.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No Products in Catalog. Click '+' to add!")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products) { product ->
                AdminProductItemCard(
                    product = product,
                    onEdit = { onEdit(product) },
                    onDelete = { onDelete(product) }
                )
            }
        }
    }
}

@Composable
fun AdminProductItemCard(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(product.imageUrl)
                    .crossfade(true)
                    .placeholder(R.drawable.img_brand_logo)
                    .error(R.drawable.img_brand_logo)
                    .build(),
                contentDescription = product.name,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Cat: ${product.category}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stock: ${product.stock}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (product.stock == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Price: $${String.format("%.2f", product.price)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Edit/Delete Action Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

// --- SUBVIEW: Categories Manager ---
@Composable
fun AdminCategoriesView(
    categories: List<Category>,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (Category) -> Unit
) {
    var newCatName by remember { mutableStateOf("") }
    var newCatIcon by remember { mutableStateOf("smartphone") } // default icon

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Quick insert panel
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Add New Category", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        label = { Text("Name") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            if (newCatName.isNotBlank()) {
                                onAddCategory(newCatName, newCatIcon)
                                newCatName = ""
                            }
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Add")
                    }
                }
            }
        }

        // Active registry list
        Text("Registered Categories", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { cat ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = getCategoryIcon(cat.iconName),
                                contentDescription = cat.name,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(cat.name, fontWeight = FontWeight.Bold)
                        }

                        IconButton(onClick = { onDeleteCategory(cat) }) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// --- SUBVIEW: Orders Manager ---
@Composable
fun AdminOrdersView(
    orders: List<Order>,
    viewModel: RehanMartViewModel
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No customer orders placed yet.")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(orders) { order ->
                AdminOrderCard(order = order, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AdminOrderCard(order: Order, viewModel: RehanMartViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val orderItems by viewModel.getOrderItems(order.id).collectAsState(initial = emptyList())

    val dateString = remember(order.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
        sdf.format(Date(order.timestamp))
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ORDER ID: #RHM-${10000 + order.id}", fontWeight = FontWeight.ExtraBold)
                    Text(order.userEmail, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }

                Surface(
                    color = when (order.status.lowercase()) {
                        "pending" -> Color(0xFFFFE0B2)
                        "shipped" -> Color(0xFFBBDEFB)
                        "delivered" -> Color(0xFFC8E6C9)
                        else -> Color(0xFFFFCDD2)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = order.status.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (order.status.lowercase()) {
                            "pending" -> Color(0xFFE65100)
                            "shipped" -> Color(0xFF0D47A1)
                            "delivered" -> Color(0xFF1B5E20)
                            else -> Color(0xFFB71C1C)
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(dateString, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Phone: ${order.shippingPhone}", fontSize = 13.sp)
                Text("Total: $${String.format("%.2f", order.totalPrice)}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            // Quick fulfillment actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.status.lowercase() == "pending") {
                    Button(
                        onClick = { viewModel.updateOrderStatus(order.id, "Shipped") },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Ship Order", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (order.status.lowercase() == "shipped") {
                    Button(
                        onClick = { viewModel.updateOrderStatus(order.id, "Delivered") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Deliver Order", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Expanded product lists
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(12.dp)
                ) {
                    Text("ITEMS BOUGHT:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    orderItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.productName} x${item.quantity}", fontSize = 12.sp)
                            Text("$${String.format("%.2f", item.price * item.quantity)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Shipping Address: ${order.shippingAddress}", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// --- SUBVIEW: Product Add/Edit Form ---
@Composable
fun AdminAddEditProductForm(
    product: Product?,
    categories: List<Category>,
    onSave: (String, String, String, Double, Double, Int, String, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var desc by remember { mutableStateOf(product?.description ?: "") }
    var category by remember { mutableStateOf(product?.category ?: categories.firstOrNull()?.name ?: "Electronics") }
    var priceStr by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var discountStr by remember { mutableStateOf(product?.discount?.toString() ?: "0") }
    var stockStr by remember { mutableStateOf(product?.stock?.toString() ?: "10") }
    var imgUrl by remember { mutableStateOf(product?.imageUrl ?: "") }
    var isFeatured by remember { mutableStateOf(product?.isFeatured ?: false) }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = if (product == null) "Upload New Product" else "Edit Product Details",
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Product Name") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = desc,
            onValueChange = { desc = it },
            label = { Text("Product Description") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            singleLine = false,
            maxLines = 4
        )

        // Category dropdown
        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            OutlinedTextField(
                value = category,
                onValueChange = {},
                readOnly = true,
                label = { Text("Category") },
                modifier = Modifier.fillMaxWidth().clickable { categoryDropdownExpanded = true },
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, "dropdown") }
            )
            DropdownMenu(
                expanded = categoryDropdownExpanded,
                onDismissRequest = { categoryDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                categories.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat.name) },
                        onClick = {
                            category = cat.name
                            categoryDropdownExpanded = false
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = priceStr,
                onValueChange = { priceStr = it },
                label = { Text("Price ($)") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = discountStr,
                onValueChange = { discountStr = it },
                label = { Text("Discount (%)") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }

        OutlinedTextField(
            value = stockStr,
            onValueChange = { stockStr = it },
            label = { Text("Stock Quantity") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        OutlinedTextField(
            value = imgUrl,
            onValueChange = { imgUrl = it },
            label = { Text("Product Image URL") },
            placeholder = { Text("Unsplash image link, etc.") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Featured Switch row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Featured Product", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Show on home page promotional slider", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
            Switch(
                checked = isFeatured,
                onCheckedChange = { isFeatured = it },
                colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
            )
        }

        // Action Rows
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val p = priceStr.toDoubleOrNull() ?: 0.0
                    val d = discountStr.toDoubleOrNull() ?: 0.0
                    val s = stockStr.toIntOrNull() ?: 10
                    if (name.isNotBlank()) {
                        onSave(name, desc, category, p, d, s, imgUrl, isFeatured)
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Product")
            }
        }
    }
}
