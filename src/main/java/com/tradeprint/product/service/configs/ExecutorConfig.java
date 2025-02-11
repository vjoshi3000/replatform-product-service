package com.tradeprint.product.service.configs;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for setting up the ExecutorService. Defines a bean for an ExecutorService
 * with a fixed thread pool.
 */
@Configuration
@Slf4j
public class ExecutorConfig {

  /**
   * Creates a bean for an ExecutorService with a fixed thread pool. The number of threads is set to
   * twice the number of available processors. The total number of threads is logged.
   *
   * @return an ExecutorService configured with a fixed thread pool
   */
  @Bean
  public ExecutorService executorService() {
    int threads = Runtime.getRuntime().availableProcessors();
    log.info("total number of threads " + threads);
    return Executors.newFixedThreadPool(threads);
  }
}
