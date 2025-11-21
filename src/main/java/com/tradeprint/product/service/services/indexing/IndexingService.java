package com.tradeprint.product.service.services.indexing;

import com.tradeprint.product.service.models.index.request.AddIndexRequest;
import com.tradeprint.product.service.models.index.request.ReindexRequest;
import com.tradeprint.product.service.models.index.request.RemoveIndexRequest;
import com.tradeprint.product.service.models.index.response.IndexServiceResponse;

public interface IndexingService {

  void addIndexAsync(AddIndexRequest request, String tenant);

  void processIndexQueue(String tenant, String environment);

  IndexServiceResponse removeIndex(RemoveIndexRequest request, String tenant);

  IndexServiceResponse reindexAll(String tenant, ReindexRequest request);
}
