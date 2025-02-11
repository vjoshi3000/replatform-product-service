package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.pricing.website.WebsitePricingRequest;
import com.tradeprint.product.service.models.pricing.website.WebsitePricingResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Interface for the Retrofit client to interact with website pricing and discount services.
 * Provides methods to validate coupons and calculate cart prices.
 */
public interface WebsitePricingServiceClient {

  /**
   * Sends a POST request to calculate the price quote for a cart based on the provided request
   * data.
   *
   * @param requestingEntity the entity making the request
   * @param websitePricingRequest the request object containing pricing details for the cart
   * @return a Call object that returns a WebsitePricingResponse when executed
   */
  @POST("v5/prices:quote")
  Call<WebsitePricingResponse> calculateCartPriceQuote(
      @Query("requestor") String requestingEntity,
      @Body WebsitePricingRequest websitePricingRequest);
}
