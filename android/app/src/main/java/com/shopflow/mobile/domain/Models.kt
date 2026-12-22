package com.shopflow.mobile.domain

data class User(val id: String, val email: String, val displayName: String, val role: String)
data class Session(val token: String, val expiresAt: String, val user: User)
data class LoginRequest(val email: String, val password: String)
data class Product(val id: String, val sku: String, val name: String, val category: String, val price: Double,
                   val stockQuantity: Int, val reorderLevel: Int, val active: Boolean, val version: Long, val updatedAt: String)
enum class Kind { SALE, RESTOCK, CORRECTION }
data class Adjustment(val operationId: String, val productId: String, val delta: Int, val kind: Kind, val reason: String)
data class Movement(val operationId: String, val productId: String, val productName: String, val sku: String, val actor: String,
                    val delta: Int, val kind: Kind, val reason: String, val quantityAfter: Int, val createdAt: String)
data class AdjustmentResult(val movement: Movement, val product: Product, val replayed: Boolean)

object StockRules {
    fun delta(kind: Kind, units: Int): Int {
        require(units in -1_000_000..1_000_000 && units != 0) { "Enter a nonzero quantity within the limit." }
        return when(kind) {
            Kind.SALE -> { require(units > 0) { "Sale quantity must be positive." }; -units }
            Kind.RESTOCK -> { require(units > 0) { "Restock quantity must be positive." }; units }
            Kind.CORRECTION -> units
        }
    }
    fun validate(product: Product, change: Int, reason: String) {
        require(product.active) { "Product is archived." }
        require(reason.isNotBlank() && reason.length <= 240) { "Enter a reason (up to 240 characters)." }
        require(product.stockQuantity.toLong() + change in 0L..1_000_000L) { "Adjustment would exceed available stock or stock limit." }
    }
}
