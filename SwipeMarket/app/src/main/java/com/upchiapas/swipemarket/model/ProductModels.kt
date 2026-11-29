package com.upchiapas.swipemarket.model

data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val description: String = "",
    val productCount: Int = 0,
)

data class Product(
    val id: String,
    val sellerId: String,
    val categoryId: Int,
    val categoryName: String,
    val categorySlug: String,
    val title: String,
    val description: String,
    val priceMxn: Double,
    val tags: List<String>,
    val status: String,
    val rejectionReason: String? = null,
    val sellerName: String,
    val isSellerVerified: Boolean,
    val sellerRating: Double = 4.8,
    val sellerReviewsCount: Int = 0,
    val sellerZoneId: Int? = null,
    val zoneName: String = "",
    val distanceKm: Double? = null,
    val distanceLabel: String = "En tu zona",
    val images: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val recommendationScore: Int = 0,
    val createdAt: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)

enum class ProductSort(val apiValue: String, val label: String) {
    RECOMMENDED("recommended", "Recomendado"),
    RECENT("recent", "Más recientes"),
    PRICE_ASC("price_asc", "Precio menor"),
    PRICE_DESC("price_desc", "Precio mayor"),
}

data class ProductFilter(
    val categorySlug: String? = null,
    val query: String = "",
    val sort: ProductSort = ProductSort.RECOMMENDED,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val maxKm: Double? = null,
    val verifiedOnly: Boolean = false,
)

data class PagedProducts(
    val items: List<Product>,
    val page: Int,
    val hasMore: Boolean,
    val total: Int,
)

enum class SwipeDirection(val apiValue: String) {
    LIKE("like"),
    DISLIKE("dislike"),
}
