package com.tradeprint.product.service.clients.retrofit;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Streaming;
import retrofit2.http.Url;

/**
 * Retrofit client that fetches the designer proof PDF from an absolute URL supplied by the
 * frontend. Streaming so the body is never buffered fully in memory.
 */
public interface ProofPdfClient {
  @Streaming
  @GET
  Call<ResponseBody> fetchProofPdf(@Url String proofPdfUrl);
}
