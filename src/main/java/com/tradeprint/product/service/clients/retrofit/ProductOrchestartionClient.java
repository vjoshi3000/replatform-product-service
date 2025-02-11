package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.Product;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface ProductOrchestartionClient {
    @GET("v3/products/{productId}/versions/{version}")
    Call<Product> getProductDetails(
            @Path("productId") String productId,
            @Path("version") int version
    );
}
