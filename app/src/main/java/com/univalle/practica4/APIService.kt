package com.univalle.practica4

import io.reactivex.rxjava3.core.Observable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path


interface APIService {

    @GET("products")
    fun getProducts(): Observable<List<Product>>

    @GET("products/{id}")
    fun getProductById(@Path("id") id: Int): Observable<Product>

    @POST("products")
    fun createProduct(@Body product: CreateProductDto): Observable<Product>

    @PATCH("products/{id}")
    fun updateProduct(
        @Path("id") id: Int,
        @Body product: UpdateProductDto
    ): Observable<Product>

    @DELETE("products/{id}")
    fun deleteProduct(@Path("id") id: Int): Observable<Int>

}