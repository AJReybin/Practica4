package com.univalle.practica4

data class Product(
    val product_id: Int,
    val name: String,
    val price: Double,
    val description: String,
    val created_at: String? = null,
    val updated_at: String? = null
)

data class CreateProductDto(
    val name: String,
    val price: Double,
    val description: String
)

data class UpdateProductDto(
    val name: String? = null,
    val price: Double? = null,
    val description: String? = null
)
