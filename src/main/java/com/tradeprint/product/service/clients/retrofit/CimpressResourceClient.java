package com.tradeprint.product.service.clients.retrofit;

import com.fasterxml.jackson.databind.JsonNode;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Url;

/**
 * Generic follower for Cimpress resources addressed by absolute URLs returned in upstream responses
 * (e.g. backbone's {@code validationUri} and the validation resource's {@code calculatedSurfaceSet}
 * href), authenticated with the Cimpress core bearer token.
 */
public interface CimpressResourceClient {
  @GET
  Call<JsonNode> getResource(@Url String url);
}
