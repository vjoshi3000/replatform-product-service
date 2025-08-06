package com.tradeprint.product.service.models;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
public class SyncExecution {

  private final String executionId;
  private final String productKey;
  private final Instant startTime;
  private final AtomicReference<Boolean> cancelled;

  public SyncExecution(String productKey) {
    this.productKey = productKey;
    this.executionId = UUID.randomUUID().toString().substring(0, 8);
    this.startTime = Instant.now();
    this.cancelled = new AtomicReference<>(false);

    log.info("Created sync execution for product '{}' with id: {}", productKey, executionId);
  }

  public void cancel() {
    if (cancelled.compareAndSet(false, true)) {
      log.info("Cancelled sync for product '{}' (execution id: {})", productKey, executionId);
    }
  }

  public boolean isCancelled() {
    return cancelled.get();
  }
}
