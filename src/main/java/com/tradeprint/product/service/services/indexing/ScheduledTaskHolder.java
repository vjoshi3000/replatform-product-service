package com.tradeprint.product.service.services.indexing;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicReference;

public class ScheduledTaskHolder {

  public final AtomicReference<ScheduledFuture<?>> debounceTaskRef = new AtomicReference<>();
  public final AtomicReference<ScheduledFuture<?>> maxWaitTaskRef = new AtomicReference<>();

  public volatile long firstEventTsMs = 0L;
}
