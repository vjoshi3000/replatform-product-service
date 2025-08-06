package com.tradeprint.product.service.enums;

public enum RetryDecision {
  RETRY_WITH_DELAY,
  HANDLE_CONFLICT,
  HANDLE_404,
  FAIL
}
