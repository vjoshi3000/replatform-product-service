package com.tradeprint.product.service.constant;

public final class RetryConstants {
  private RetryConstants() {}

  public static final int MAX_RETRY_ATTEMPTS = 5;
  public static final long INITIAL_DELAY_MS = 2000;
  public static final double BACKOFF_MULTIPLIER = 1.0;
  public static final long MAX_DELAY_MS = 10000;
}
