package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String = "",
    val category: String,
    val price: Double,
    val discount: Double = 0.0, // e.g. 10.0 for 10%
    val stock: Int = 10,
    val rating: Float = 4.5f,
    val reviewsCount: Int = 0,
    val imageUrl: String = "", // Holds resource ID name (e.g. "ic_launcher_foreground") or a URL
    val isFeatured: Boolean = false,
    val isNewArrival: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
) {
    // Helper to calculate the active final price
    val finalPrice: Double
        get() = price * (1.0 - (discount / 100.0))
}

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val iconName: String // E.g., "phone", "clothing", "electronics", etc.
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey val email: String, // Unique identifier
    val passwordHash: String,
    val displayName: String,
    val avatarUrl: String = "",
    val isAdmin: Boolean = false
)

@Entity(tableName = "cart_items")
data class CartItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val userEmail: String,
    val quantity: Int = 1
)

@Entity(tableName = "wishlist_items")
data class WishlistItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val userEmail: String
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userEmail: String,
    val shippingAddress: String,
    val shippingPhone: String,
    val paymentMethod: String,
    val totalPrice: Double,
    val status: String = "Pending", // Pending, Shipped, Delivered, Cancelled
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "order_items")
data class OrderItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val productId: Int,
    val productName: String,
    val price: Double, // Price at purchase time
    val quantity: Int
)

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val userEmail: String,
    val userName: String,
    val rating: Float,
    val comment: String,
    val timestamp: Long = System.currentTimeMillis()
)
