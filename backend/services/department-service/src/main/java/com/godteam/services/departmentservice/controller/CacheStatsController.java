package com.godteam.services.departmentservice.controller;

import com.godteam.services.departmentservice.dto.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller for cache statistics
 */
@Slf4j
@RestController
@RequestMapping("/cache")
@RequiredArgsConstructor
public class CacheStatsController {

    private final CacheManager cacheManager;

    /**
     * Get cache statistics
     * GET /cache/stats
     * Quyền: ADMIN, HR
     */
    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCacheStats() {
        log.info("Getting cache statistics");

        Map<String, Object> stats = new HashMap<>();
        Map<String, Object> cacheDetails = new HashMap<>();

        cacheManager.getCacheNames().forEach(cacheName -> {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                Map<String, Object> cacheInfo = new HashMap<>();
                cacheInfo.put("name", cacheName);
                
                // Try to get native cache info (Redis-specific)
                Object nativeCache = cache.getNativeCache();
                if (nativeCache != null) {
                    cacheInfo.put("type", nativeCache.getClass().getSimpleName());
                }
                
                cacheDetails.put(cacheName, cacheInfo);
            }
        });

        stats.put("caches", cacheDetails);
        stats.put("totalCaches", cacheDetails.size());
        stats.put("cacheManager", cacheManager.getClass().getSimpleName());

        ApiResponse<Map<String, Object>> response = ApiResponse.success(
                stats,
                "Cache statistics retrieved successfully");

        return ResponseEntity.ok(response);
    }
}

