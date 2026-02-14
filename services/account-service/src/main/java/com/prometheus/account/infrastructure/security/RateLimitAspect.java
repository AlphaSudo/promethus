package com.prometheus.account.infrastructure.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AOP aspect that enforces per-user rate limiting on annotated methods.
 *
 * Uses in-memory Bucket4j token buckets keyed by JWT subject (user ID).
 * Each user gets an independent rate limit bucket.
 *
 * For production at scale, replace the ConcurrentHashMap with a Redis-backed
 * Bucket4j proxy store so rate limits are shared across multiple pods.
 */
@Aspect
@Component
public class RateLimitAspect {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAspect.class);

    /**
     * Per-user buckets, keyed by "{userId}:{methodSignature}".
     */
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Around("@annotation(rateLimit)")
    public Object enforceRateLimit(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {

        String userId = extractUserId();
        String methodKey = joinPoint.getSignature().toShortString();
        String bucketKey = userId + ":" + methodKey;

        Bucket bucket = buckets.computeIfAbsent(bucketKey,
                k -> createBucket(rateLimit.maxRequests(), rateLimit.windowSeconds()));

        if (bucket.tryConsume(1)) {
            return joinPoint.proceed();
        }

        log.warn("Rate limit exceeded for user={} on method={}", userId, methodKey);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.TOO_MANY_REQUESTS,
                "Rate limit exceeded. Please wait before retrying.");
        problem.setType(URI.create("https://prometheus.com/errors/rate-limit-exceeded"));
        problem.setTitle("Too Many Requests");
        problem.setProperty("retryAfterSeconds", rateLimit.windowSeconds());
        problem.setProperty("timestamp", Instant.now());

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(problem);
    }

    private Bucket createBucket(int maxRequests, int windowSeconds) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(maxRequests)
                .refillGreedy(maxRequests, Duration.ofSeconds(windowSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return "anonymous";
    }
}
