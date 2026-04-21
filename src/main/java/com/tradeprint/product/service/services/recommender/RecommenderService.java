package com.tradeprint.product.service.services.recommender;

import com.tradeprint.product.service.models.recommender.request.AddRecommenderRequest;
import com.tradeprint.product.service.models.recommender.response.RecommenderServiceResponse;

public interface RecommenderService {

  RecommenderServiceResponse addRecommendation(AddRecommenderRequest request, String tenant);

  RecommenderServiceResponse removeRecommendation(
      String contentType, String contentId, String environment, String tenant);

  void syncAllPages(String tenant, String environment);
}
