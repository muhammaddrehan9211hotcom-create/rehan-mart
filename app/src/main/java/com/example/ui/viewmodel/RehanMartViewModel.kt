package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RehanMartViewModel(
    application: Application,
    private val repository: RehanMartRepository
) : AndroidViewModel(application) {

    // --- Authentication State ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // --- Core Catalog State ---
    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Catalog Filtering & Searching ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Dynamically filtered products list
    val filteredProducts: StateFlow<List<Product>> = combine(
        products,
        _searchQuery,
        _selectedCategory
    ) { prods, query, cat ->
        prods.filter { product ->
            val matchQuery = query.isEmpty() || product.name.contains(query, ignoreCase = true) ||
                    product.description.contains(query, ignoreCase = true)
            val matchCategory = cat == null || product.category == cat
            matchQuery && matchCategory
        }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Cart & Wishlist State ---
    val cartProducts: StateFlow<List<Pair<Product, Int>>> = combine(
        currentUser,
        products
    ) { user, prods ->
        if (user == null) emptyList()
        else {
            val cartItems = repository.getCartForUser(user.email).first()
            cartItems.mapNotNull { item ->
                val p = prods.find { it.id == item.productId }
                if (p != null) p to item.quantity else null
            }
        }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartTotal: StateFlow<Double> = cartProducts
        .map { list -> list.sumOf { it.first.finalPrice * it.second } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val wishlistProducts: StateFlow<List<Product>> = combine(
        currentUser,
        products
    ) { user, prods ->
        if (user == null) emptyList()
        else {
            val wishlist = repository.getWishlistForUser(user.email).first()
            wishlist.mapNotNull { item -> prods.find { it.id == item.productId } }
        }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Customer Order State ---
    val customerOrders: StateFlow<List<Order>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else repository.getOrdersForUser(user.email)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Admin Order State ---
    val allOrders: StateFlow<List<Order>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Settings / Theme State ---
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // --- Loading/Status UI State ---
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    // --- Auth Actions ---
    fun setQuery(q: String) {
        _searchQuery.value = q
    }

    fun setCategory(cat: String?) {
        _selectedCategory.value = cat
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun login(email: String, pass: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            _authError.value = null
            val user = repository.getUserByEmailSync(email)
            if (user != null && user.passwordHash == pass) {
                _currentUser.value = user
                onResult(true)
            } else {
                _authError.value = "Invalid email or password"
                onResult(false)
            }
            _isProcessing.value = false
        }
    }

    fun signUp(email: String, pass: String, name: String, isAdmin: Boolean, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            _authError.value = null
            if (email.isBlank() || pass.isBlank() || name.isBlank()) {
                _authError.value = "All fields are required"
                onResult(false)
                _isProcessing.value = false
                return@launch
            }

            val existing = repository.getUserByEmailSync(email)
            if (existing != null) {
                _authError.value = "Email is already registered"
                onResult(false)
            } else {
                val newUser = User(
                    email = email,
                    passwordHash = pass,
                    displayName = name,
                    isAdmin = isAdmin
                )
                repository.insertUser(newUser)
                _currentUser.value = newUser
                onResult(true)
            }
            _isProcessing.value = false
        }
    }

    fun googleSignIn(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            _authError.value = null
            val googleEmail = "google.user@rehanmart.com"
            val existing = repository.getUserByEmailSync(googleEmail)
            if (existing != null) {
                _currentUser.value = existing
            } else {
                val googleUser = User(
                    email = googleEmail,
                    passwordHash = "google_auth_oauth_simulated",
                    displayName = "Google Customer",
                    isAdmin = false
                )
                repository.insertUser(googleUser)
                _currentUser.value = googleUser
            }
            onResult(true)
            _isProcessing.value = false
        }
    }

    fun logout() {
        _currentUser.value = null
        _selectedCategory.value = null
        _searchQuery.value = ""
    }

    // --- Shopping Cart Actions ---
    fun addToCart(product: Product, quantity: Int = 1) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.addProductToCart(product.id, user.email, quantity)
        }
    }

    fun updateCartQuantity(productId: Int, delta: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val cartItems = repository.getCartForUser(user.email).first()
            val match = cartItems.find { it.productId == productId } ?: return@launch
            val newQty = match.quantity + delta
            if (newQty <= 0) {
                repository.deleteCartItem(match)
            } else {
                repository.updateCartItem(match.copy(quantity = newQty))
            }
        }
    }

    fun removeFromCart(productId: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val cartItems = repository.getCartForUser(user.email).first()
            val match = cartItems.find { it.productId == productId } ?: return@launch
            repository.deleteCartItem(match)
        }
    }

    // --- Wishlist Actions ---
    fun toggleWishlist(product: Product) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleWishlist(product.id, user.email)
        }
    }

    fun isProductInWishlist(productId: Int): Flow<Boolean> {
        val user = _currentUser.value ?: return flowOf(false)
        return repository.getWishlistForUser(user.email).map { list ->
            list.any { it.productId == productId }
        }
    }

    // --- Checkout & Orders Actions ---
    fun placeOrder(address: String, phone: String, payment: String, onComplete: (Boolean) -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isProcessing.value = true
            val items = cartProducts.value
            if (items.isEmpty()) {
                onComplete(false)
                _isProcessing.value = false
                return@launch
            }

            val orderId = repository.placeOrder(user.email, address, phone, payment, items)
            onComplete(orderId != -1L)
            _isProcessing.value = false
        }
    }

    fun updateOrderStatus(orderId: Int, newStatus: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
        }
    }

    // --- Reviews Actions ---
    fun addProductReview(productId: Int, rating: Float, comment: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.addReview(
                productId = productId,
                userEmail = user.email,
                userName = user.displayName,
                rating = rating,
                comment = comment
            )
        }
    }

    fun getReviewsForProduct(productId: Int): Flow<List<Review>> {
        return repository.getReviewsForProduct(productId)
    }

    // --- Admin Product Actions ---
    fun addProduct(
        name: String,
        desc: String,
        category: String,
        price: Double,
        discount: Double,
        stock: Int,
        imageUrl: String,
        isFeatured: Boolean
    ) {
        viewModelScope.launch {
            val newProduct = Product(
                name = name,
                description = desc,
                category = category,
                price = price,
                discount = discount,
                stock = stock,
                imageUrl = imageUrl.ifBlank { "https://images.unsplash.com/photo-1523275335684-37898b6baf30?q=80&w=600" },
                isFeatured = isFeatured,
                isNewArrival = true
            )
            repository.insertProduct(newProduct)
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // --- Admin Category Actions ---
    fun getProductById(id: Int): Flow<Product?> {
        return repository.getProductById(id)
    }

    fun getOrderItems(orderId: Int): Flow<List<OrderItem>> {
        return repository.getOrderItems(orderId)
    }

    fun addCategory(name: String, icon: String) {
        viewModelScope.launch {
            repository.insertCategory(Category(name = name, iconName = icon))
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }
}

class RehanMartViewModelFactory(
    private val application: Application,
    private val repository: RehanMartRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RehanMartViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RehanMartViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
