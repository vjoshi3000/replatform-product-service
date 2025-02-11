package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.enums.CacheName;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cache2k.Cache;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for managing cache operations.
 *
 * <p>This controller provides endpoints for removing specific cache entries or clearing all entries
 * from a specified cache. It supports operations to handle caches containing various types of data
 * such as tenant configurations, cart configurations, and commercetool tokens.
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/api/v0/cache")
@AllArgsConstructor
@Tag(name = "Cache Operation (Internal Use)")
@Hidden
public class CacheController {

  private final Cache<String, TenantConfiguration> tenantConfigCache;
  private final Cache<String, String> tenantCommercetoolTokenCache;

  /**
   * Removes a specific entry from the cache.
   *
   * <p>This endpoint removes an entry identified by the {@code key} from the cache specified by the
   * {@code cacheName} path variable. The cache is retrieved using the method, and the entry is
   * removed using the {@link Cache#peekAndRemove(Object)} method.
   *
   * @param cacheName The name of the cache from which the entry will be removed. This parameter is
   *     hidden from documentation.
   * @param key The key of the cache entry to be removed. This parameter is hidden from
   *     documentation.
   * @return A {@link ResponseEntity} with a status of {@code OK} and the value of the removed cache
   *     entry, or {@code null} if the entry did not exist.
   * @throws IllegalArgumentException If {@code cacheName} does not correspond to a valid cache or
   *     if the key is invalid.
   */
  @Operation(summary = "Remove the cache key")
  @Parameters({
    @Parameter(name = "cache", description = "cache name", hidden = true),
    @Parameter(name = "key", description = "cache key", hidden = true)
  })
  @DeleteMapping("/{cacheName}/key/{key}")
  public ResponseEntity<Object> removeCacheEntry(
      @PathVariable String cacheName, @PathVariable String key) {
    Cache cache = getCahce(CacheName.valueOf(cacheName));
    return ResponseEntity.status(HttpStatus.OK).body(cache.peekAndRemove(key));
  }

  /**
   * Removes all entries from the specified cache.
   *
   * <p>This endpoint clears all entries from the cache identified by the {@code cacheName} path
   * variable. The cache to be cleared is retrieved using the method, and all entries are removed.
   *
   * @param cacheName The name of the cache to be cleared. This parameter is hidden from
   *     documentation.
   * @return A {@link ResponseEntity} with a status of {@code OK} and a message indicating
   *     successful cache removal.
   * @throws IllegalArgumentException If {@code cacheName} does not correspond to a valid cache.
   */
  @Operation(summary = "Remove the cache")
  @Parameters({@Parameter(name = "cache", description = "cache name", hidden = true)})
  @DeleteMapping("/{cacheName}")
  public ResponseEntity<String> removeAllEntryOfCache(@PathVariable String cacheName) {
    Cache cache = getCahce(CacheName.valueOf(cacheName));
    cache.removeAll();
    return ResponseEntity.status(HttpStatus.OK).body("cache remove with success");
  }

  //  @GetMapping("/{cacheName}/key/{key}")
  //  public ResponseEntity<Object> getCacahe(
  //      @PathVariable String cacheName, @PathVariable String key) {
  //    Cache cache = getCahce(CacheName.valueOf(cacheName));
  //    Object cachedData = cache.get(key);
  //    return ResponseEntity.status(HttpStatus.OK).body(cachedData);
  //  }

  /**
   * Retrieves the cache instance based on the provided {@link CacheName}.
   *
   * <p>This method maps the given {@code cacheName} to the corresponding {@link Cache} instance. If
   * the {@code cacheName} does not match any known cache, an exception is thrown.
   *
   * @param cacheName The name of the cache to be retrieved.
   * @return The {@link Cache} instance corresponding to the provided {@code cacheName}.
   * @throws BusinessException If the {@code cacheName} does not correspond to a valid cache.
   */
  private Cache getCahce(CacheName cacheName) {
    if (cacheName.equals(CacheName.TENANT_CONFIGURATION)) {
      return tenantConfigCache;
    } else if (cacheName.equals(CacheName.TENANT_COMMERCETOOLS_TOKEN)) {
      return tenantCommercetoolTokenCache;
    } else {
      throw new BusinessException(ErrorCode.BAD_REQUEST, "no cache present.");
    }
  }
}
