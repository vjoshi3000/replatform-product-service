package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.commercetools.Category;
import com.tradeprint.product.service.models.commercetools.CategoryPagedQueryResponse;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface CommercetoolsClient {

  @GET("{tenant}/categories/{categoryId}")
  Call<Category> getCategory(@Path("tenant") String tenant, @Path("categoryId") String categoryId);

  @GET("{tenant}/categories")
  Call<CategoryPagedQueryResponse> queryCategories(
      @Path("tenant") String tenant, @Query("where") String where);

  @GET("{tenant}/products/key={key}")
  Call<CommercetoolsProduct> getProductByKey(
      @Path("tenant") String tenant, @Path("key") String key);
}
