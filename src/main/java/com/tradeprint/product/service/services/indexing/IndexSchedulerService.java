package com.tradeprint.product.service.services.indexing;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class IndexSchedulerService {

  private final RedisTemplate<String, String> redisTemplate;
  private final ApplicationContext applicationContext;

  @Value("${algolia.indexing.debounce-seconds:30}")
  private int debounceSeconds;

  @Value("${algolia.indexing.max-wait-seconds:600}")
  private int maxWaitSeconds;

  @Value("${algolia.indexing.scheduler-pool-size:2}")
  private int schedulerPoolSize;

  private static final String REINDEX_PENDING_KEY = "algolia:reindex:pending:";

  private ScheduledExecutorService scheduler;
  private final ConcurrentHashMap<String, ScheduledTaskHolder> scheduledTasks =
      new ConcurrentHashMap<>();

  @PostConstruct
  public void init() {
    this.scheduler =
        Executors.newScheduledThreadPool(
            schedulerPoolSize,
            new ThreadFactory() {
              private int counter = 0;

              @Override
              public Thread newThread(Runnable r) {
                return new Thread(r, "reindex-scheduler-" + counter++);
              }
            });

    log.info(
        "ReindexSchedulerService initialized with debounce={}s maxWait={}s poolSize={}",
        debounceSeconds,
        maxWaitSeconds,
        schedulerPoolSize);
  }

  @PreDestroy
  public void shutdown() {
    log.info("Shutting down ReindexSchedulerService scheduler");
    if (scheduler != null) {
      scheduler.shutdown();
      try {
        if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
          scheduler.shutdownNow();
        }
      } catch (InterruptedException e) {
        scheduler.shutdownNow();
        Thread.currentThread().interrupt();
      }
    }
  }

  public void queueIndex(
      String tenant, String environment, String productPageId, String indexingServiceBeanName) {
    String tenantEnvKey = tenant + ":" + environment;

    // Add to Redis set of pending productPageIds
    String redisKey = REINDEX_PENDING_KEY + tenantEnvKey;
    try {
      redisTemplate.opsForSet().add(redisKey, productPageId);
    } catch (Exception e) {
      // Redis failures should be surfaced but not break scheduling
      log.warn("Failed to add productPageId to redis set {}: {}", redisKey, e.getMessage());
    }

    ScheduledTaskHolder holder =
        scheduledTasks.computeIfAbsent(tenantEnvKey, k -> new ScheduledTaskHolder());

    long now = System.currentTimeMillis();
    synchronized (holder) {
      if (holder.firstEventTsMs == 0L) {
        holder.firstEventTsMs = now;
        scheduleMaxWaitProcessing(
            tenant, environment, holder, tenantEnvKey, indexingServiceBeanName);
      }
      // always (re)schedule debounce when new event arrives
      scheduleDebounceProcessing(
          tenant, environment, holder, tenantEnvKey, indexingServiceBeanName);
    }

    log.debug(
        "Queued productPageId={} for tenant={} env={} (debounce={}s maxWait={}s)",
        productPageId,
        tenant,
        environment,
        debounceSeconds,
        maxWaitSeconds);
  }

  private void scheduleDebounceProcessing(
      String tenant,
      String environment,
      ScheduledTaskHolder holder,
      String tenantEnvKey,
      String indexingServiceBeanName) {

    // cancel existing debounce if present
    ScheduledFuture<?> existing = holder.debounceTaskRef.get();
    if (existing != null && !existing.isDone()) {
      try {
        existing.cancel(false);
      } catch (Exception ignored) {
        log.warn("Failed to cancel existing debounce task");
      }
    }

    ScheduledFuture<?> newDebounce =
        scheduler.schedule(
            () ->
                runDebounceTask(tenant, environment, holder, tenantEnvKey, indexingServiceBeanName),
            debounceSeconds,
            TimeUnit.SECONDS);

    holder.debounceTaskRef.set(newDebounce);
    log.debug(
        "Debounce scheduled for tenant={} env={} in {}s", tenant, environment, debounceSeconds);
  }

  private void scheduleMaxWaitProcessing(
      String tenant,
      String environment,
      ScheduledTaskHolder holder,
      String tenantEnvKey,
      String indexingServiceBeanName) {

    ScheduledFuture<?> existingMax = holder.maxWaitTaskRef.get();
    if (existingMax != null && !existingMax.isDone()) {
      return;
    }

    ScheduledFuture<?> maxWaitFuture =
        scheduler.schedule(
            () ->
                runMaxWaitTask(tenant, environment, holder, tenantEnvKey, indexingServiceBeanName),
            maxWaitSeconds,
            TimeUnit.SECONDS);

    holder.maxWaitTaskRef.set(maxWaitFuture);
    log.debug(
        "Max-wait scheduled for tenant={} env={} in {}s", tenant, environment, maxWaitSeconds);
  }

  private void runDebounceTask(
      String tenant,
      String environment,
      ScheduledTaskHolder holder,
      String tenantEnvKey,
      String indexingServiceBeanName) {

    synchronized (holder) {
      try {
        // Cancel max-wait since debounce fired
        ScheduledFuture<?> mw = holder.maxWaitTaskRef.getAndSet(null);
        if (mw != null && !mw.isDone()) {
          try {
            mw.cancel(false);
          } catch (Exception ignored) {
            log.warn("Failed to cancel max-wait on debounce");
          }
        }

        processQueuedItems(tenant, environment, indexingServiceBeanName);

      } catch (Exception e) {
        log.error(
            "Error processing reindex queue (debounce) tenant={} env={}", tenant, environment, e);
      } finally {
        // reset holder state and remove; subsequent events will recreate the holder
        holder.firstEventTsMs = 0L;
        holder.debounceTaskRef.set(null);
        scheduledTasks.remove(tenantEnvKey, holder);
      }
    }
  }

  private void runMaxWaitTask(
      String tenant,
      String environment,
      ScheduledTaskHolder holder,
      String tenantEnvKey,
      String indexingServiceBeanName) {

    synchronized (holder) {
      try {
        log.info("Max wait reached. Forcing reindex for tenant={} env={}", tenant, environment);

        // Cancel debounce if still pending
        ScheduledFuture<?> db = holder.debounceTaskRef.getAndSet(null);
        if (db != null && !db.isDone()) {
          try {
            db.cancel(false);
          } catch (Exception ignored) {
            log.warn("Failed to cancel debounce task on max-wait");
          }
        }

        processQueuedItems(tenant, environment, indexingServiceBeanName);

      } catch (Exception e) {
        log.error("Error in max-wait processing tenant={} env={}", tenant, environment, e);
      } finally {
        holder.firstEventTsMs = 0L;
        holder.maxWaitTaskRef.set(null);
        scheduledTasks.remove(tenantEnvKey, holder);
      }
    }
  }

  private void processQueuedItems(
      String tenant, String environment, String indexingServiceBeanName) {
    // Resolve IndexingService bean by name and call its processIndexQueue method
    try {
      IndexingService indexingService =
          applicationContext.getBean(indexingServiceBeanName, IndexingService.class);
      indexingService.processIndexQueue(tenant, environment);
    } catch (Exception e) {
      log.error(
          "Failed to resolve or invoke indexing service bean '{}': {}",
          indexingServiceBeanName,
          e.getMessage(),
          e);
    }
  }
}
