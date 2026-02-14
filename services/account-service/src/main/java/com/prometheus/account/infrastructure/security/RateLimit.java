package com.prometheus.account.infrastructure.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Rate limit annotation for controller methods.
 * 
 * Uses token bucket algorithm (Bucket4j) to limit requests per user.
 * Applied per-JWT-subject, so each authenticated user has an independent
 * bucket.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * Maximum number of requests allowed in the time window.
     */
    int maxRequests() default 20;

    /**
     * Time window in seconds.
     */
    int windowSeconds() default 60;
}
