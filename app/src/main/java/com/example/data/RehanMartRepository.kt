package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RehanMartRepository(private val db: AppDatabase) {

    private val productDao = db.productDao()
    private val categoryDao = db.categoryDao()
    private val userDao = db.userDao()
    private val cartDao = db.cartDao()
    private val wishlistDao = db.wishlistDao()
    private val orderDao = db.orderDao()
    private val reviewDao = db.reviewDao()

    // Coroutine scope to run database seeding in the background
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    init {
        repositoryScope.launch {
            seedDatabaseIfNeeded()
        }
    }

    // --- Product Operations ---
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    fun getProductById(id: Int): Flow<Product?> = productDao.getProductById(id)
    suspend fun insertProduct(product: Product) = productDao.insertProduct(product)
    suspend fun updateProduct(product: Product) = productDao.updateProduct(product)
    suspend fun deleteProduct(product: Product) = productDao.deleteProduct(product)

    // --- Category Operations ---
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    suspend fun insertCategory(category: Category) = categoryDao.insertCategory(category)
    suspend fun deleteCategory(category: Category) = categoryDao.deleteCategory(category)

    // --- User Operations ---
    fun getUserByEmail(email: String): Flow<User?> = userDao.getUserByEmail(email)
    suspend fun getUserByEmailSync(email: String): User? = userDao.getUserByEmailSync(email)
    suspend fun insertUser(user: User) = userDao.insertUser(user)

    // --- Cart Operations ---
    fun getCartForUser(email: String): Flow<List<CartItem>> = cartDao.getCartForUser(email)
    suspend fun addProductToCart(productId: Int, email: String, qty: Int = 1) {
        val existingItems = cartDao.getCartForUser(email).first()
        val match = existingItems.find { it.productId == productId }
        if (match != null) {
            cartDao.updateCartItem(match.copy(quantity = match.quantity + qty))
        } else {
            cartDao.insertCartItem(CartItem(productId = productId, userEmail = email, quantity = qty))
        }
    }
    suspend fun updateCartItemQty(cartItemId: Int, newQty: Int) {
        if (newQty <= 0) {
            // Remove item
            // Need to retrieve full cart item to delete it properly
        }
    }
    suspend fun updateCartItem(cartItem: CartItem) = cartDao.updateCartItem(cartItem)
    suspend fun deleteCartItem(cartItem: CartItem) = cartDao.deleteCartItem(cartItem)
    suspend fun clearCartForUser(email: String) = cartDao.clearCartForUser(email)

    // --- Wishlist Operations ---
    fun getWishlistForUser(email: String): Flow<List<WishlistItem>> = wishlistDao.getWishlistForUser(email)
    suspend fun toggleWishlist(productId: Int, email: String) {
        val current = wishlistDao.getWishlistForUser(email).first()
        val match = current.find { it.productId == productId }
        if (match != null) {
            wishlistDao.deleteWishlistItem(productId, email)
        } else {
            wishlistDao.insertWishlistItem(WishlistItem(productId = productId, userEmail = email))
        }
    }

    // --- Order Operations ---
    val allOrders: Flow<List<Order>> = orderDao.getAllOrders()
    fun getOrdersForUser(email: String): Flow<List<Order>> = orderDao.getOrdersForUser(email)
    fun getOrderItems(orderId: Int): Flow<List<OrderItem>> = orderDao.getOrderItems(orderId)
    fun getOrderItemsForOrders(orderIds: List<Int>): Flow<List<OrderItem>> = orderDao.getOrderItemsForOrders(orderIds)

    suspend fun placeOrder(
        email: String,
        address: String,
        phone: String,
        paymentMethod: String,
        cartProducts: List<Pair<Product, Int>>
    ): Long {
        if (cartProducts.isEmpty()) return -1L

        val totalPrice = cartProducts.sumOf { it.first.finalPrice * it.second }
        val order = Order(
            userEmail = email,
            shippingAddress = address,
            shippingPhone = phone,
            paymentMethod = paymentMethod,
            totalPrice = totalPrice,
            status = "Pending"
        )
        val orderId = orderDao.insertOrder(order).toInt()

        val orderItems = cartProducts.map { (product, quantity) ->
            // Deduct stock
            val updatedProduct = product.copy(stock = (product.stock - quantity).coerceAtLeast(0))
            productDao.updateProduct(updatedProduct)

            OrderItem(
                orderId = orderId,
                productId = product.id,
                productName = product.name,
                price = product.finalPrice,
                quantity = quantity
            )
        }
        orderDao.insertOrderItems(orderItems)
        cartDao.clearCartForUser(email)

        return orderId.toLong()
    }

    suspend fun updateOrderStatus(orderId: Int, status: String) {
        orderDao.updateOrderStatus(orderId, status)
    }

    // --- Review Operations ---
    fun getReviewsForProduct(productId: Int): Flow<List<Review>> = reviewDao.getReviewsForProduct(productId)
    suspend fun addReview(productId: Int, userEmail: String, userName: String, rating: Float, comment: String) {
        val review = Review(
            productId = productId,
            userEmail = userEmail,
            userName = userName,
            rating = rating,
            comment = comment
        )
        reviewDao.insertReview(review)

        // Dynamically update product's overall rating and review counts
        val reviews = reviewDao.getReviewsForProduct(productId).first()
        val count = reviews.size
        val avgRating = if (count > 0) reviews.map { it.rating }.sum() / count else rating

        val currentProduct = productDao.getProductById(productId).first()
        if (currentProduct != null) {
            productDao.updateProduct(
                currentProduct.copy(
                    rating = avgRating,
                    reviewsCount = count
                )
            )
        }
    }

    // --- Seed Database ---
    private suspend fun seedDatabaseIfNeeded() {
        val existingCategories = categoryDao.getAllCategories().first()
        if (existingCategories.isEmpty()) {
            val categories = listOf(
                Category(name = "Electronics", iconName = "smartphone"),
                Category(name = "Fashion", iconName = "checkroom"),
                Category(name = "Shoes", iconName = "footwear"),
                Category(name = "Watches", iconName = "watch"),
                Category(name = "Groceries", iconName = "shopping_basket")
            )
            categoryDao.insertCategories(categories)

            val products = listOf(
                Product(
                    name = "REHAN Pro Phone 15",
                    category = "Electronics",
                    price = 1099.0,
                    discount = 12.0,
                    stock = 12,
                    rating = 4.8f,
                    reviewsCount = 2,
                    imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?q=80&w=600",
                    isFeatured = true,
                    isNewArrival = true
                ),
                Product(
                    name = "REHAN UltraBook X",
                    category = "Electronics",
                    price = 1499.0,
                    discount = 8.0,
                    stock = 5,
                    rating = 4.9f,
                    reviewsCount = 1,
                    imageUrl = "https://images.unsplash.com/photo-1496181130204-755241524eab?q=80&w=600",
                    isFeatured = true,
                    isNewArrival = true
                ),
                Product(
                    name = "Leather Wingtip Oxfords",
                    category = "Shoes",
                    price = 145.0,
                    discount = 15.0,
                    stock = 15,
                    rating = 4.6f,
                    reviewsCount = 0,
                    imageUrl = "https://images.unsplash.com/photo-1533867617858-e7b97e060509?q=80&w=600",
                    isFeatured = true,
                    isNewArrival = false
                ),
                Product(
                    name = "Sport Cushioned Sneakers",
                    category = "Shoes",
                    price = 85.0,
                    discount = 20.0,
                    stock = 25,
                    rating = 4.7f,
                    reviewsCount = 1,
                    imageUrl = "https://images.unsplash.com/photo-1460353581641-37baddab0fa2?q=80&w=600",
                    isFeatured = false,
                    isNewArrival = true
                ),
                Product(
                    name = "Premium Cotton Hoodie",
                    category = "Fashion",
                    price = 65.0,
                    discount = 10.0,
                    stock = 30,
                    rating = 4.4f,
                    reviewsCount = 0,
                    imageUrl = "https://images.unsplash.com/photo-1556821840-3a63f95609a7?q=80&w=600",
                    isFeatured = false,
                    isNewArrival = true
                ),
                Product(
                    name = "Waterproof Active Windbreaker",
                    category = "Fashion",
                    price = 95.0,
                    discount = 15.0,
                    stock = 18,
                    rating = 4.5f,
                    reviewsCount = 0,
                    imageUrl = "https://images.unsplash.com/photo-1548883354-7622d03aca27?q=80&w=600",
                    isFeatured = true,
                    isNewArrival = false
                ),
                Product(
                    name = "Stealth Chronograph Watch",
                    category = "Watches",
                    price = 299.0,
                    discount = 25.0,
                    stock = 7,
                    rating = 4.7f,
                    reviewsCount = 1,
                    imageUrl = "https://images.unsplash.com/photo-1524592094714-0f0654e20314?q=80&w=600",
                    isFeatured = true,
                    isNewArrival = false
                ),
                Product(
                    name = "Gold Luxury Heritage Watch",
                    category = "Watches",
                    price = 850.0,
                    discount = 10.0,
                    stock = 3,
                    rating = 4.9f,
                    reviewsCount = 0,
                    imageUrl = "https://images.unsplash.com/photo-1547996160-81dfa63595aa?q=80&w=600",
                    isFeatured = true,
                    isNewArrival = true
                ),
                Product(
                    name = "Rich Golden Honey (1kg)",
                    category = "Groceries",
                    price = 18.50,
                    discount = 0.0,
                    stock = 40,
                    rating = 4.8f,
                    reviewsCount = 1,
                    imageUrl = "https://images.unsplash.com/photo-1587049352846-4a222e784d38?q=80&w=600",
                    isFeatured = false,
                    isNewArrival = false
                ),
                Product(
                    name = "Raw Ceremonial Matcha",
                    category = "Groceries",
                    price = 24.0,
                    discount = 5.0,
                    stock = 22,
                    rating = 4.6f,
                    reviewsCount = 0,
                    imageUrl = "https://images.unsplash.com/photo-1536256263959-770b48d82b0a?q=80&w=600",
                    isFeatured = false,
                    isNewArrival = true
                )
            )
            productDao.insertProducts(products)

            // Seed sample Users (including Admin and standard Customer)
            userDao.insertUser(
                User(
                    email = "admin@rehanmart.com",
                    passwordHash = "admin123",
                    displayName = "Admin Rehan",
                    isAdmin = true
                )
            )
            userDao.insertUser(
                User(
                    email = "customer@rehanmart.com",
                    passwordHash = "customer123",
                    displayName = "Sajid Rehan",
                    isAdmin = false
                )
            )

            // Seed sample reviews
            // Find products by name to assign appropriate ID
            val allProds = productDao.getAllProducts().first()
            allProds.find { it.name == "REHAN Pro Phone 15" }?.id?.let { pid ->
                reviewDao.insertReview(
                    Review(productId = pid, userEmail = "customer@rehanmart.com", userName = "Sajid Rehan", rating = 5.0f, comment = "This phone is incredible! Sleek, fast, and gorgeous. Highly recommend!")
                )
                reviewDao.insertReview(
                    Review(productId = pid, userEmail = "alex@test.com", userName = "Alex Johnson", rating = 4.6f, comment = "Best display on any mobile device. Processing speed is stellar.")
                )
            }
            allProds.find { it.name == "REHAN UltraBook X" }?.id?.let { pid ->
                reviewDao.insertReview(
                    Review(productId = pid, userEmail = "customer@rehanmart.com", userName = "Sajid Rehan", rating = 4.9f, comment = "My primary coding driver now. Compilation takes seconds, and the form factor is razor-thin!")
                )
            }
            allProds.find { it.name == "Sport Cushioned Sneakers" }?.id?.let { pid ->
                reviewDao.insertReview(
                    Review(productId = pid, userEmail = "customer@rehanmart.com", userName = "Sajid Rehan", rating = 4.7f, comment = "Amazing cushioning for long jogs. Feels like walking on clouds!")
                )
            }
            allProds.find { it.name == "Stealth Chronograph Watch" }?.id?.let { pid ->
                reviewDao.insertReview(
                    Review(productId = pid, userEmail = "customer@rehanmart.com", userName = "Sajid Rehan", rating = 4.7f, comment = "Extremely robust and masculine timepiece. The black matte finish looks sleek.")
                )
            }
            allProds.find { it.name == "Rich Golden Honey (1kg)" }?.id?.let { pid ->
                reviewDao.insertReview(
                    Review(productId = pid, userEmail = "customer@rehanmart.com", userName = "Sajid Rehan", rating = 4.8f, comment = "Rich, flavorful, 100% natural. Great in herbal teas!")
                )
            }
        }
    }
}
