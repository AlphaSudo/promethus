package com.prometheus.account.infrastructure.config;

import org.springframework.boot.web.embedded.tomcat.TomcatProtocolHandlerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executors;

/**
 * Java 21 Virtual Threads Configuration.
 * 
 * Virtual threads (Project Loom) provide:
 * - Lightweight threads (millions can run concurrently)
 * - No need for reactive programming complexity
 * - Simple blocking code with async performance
 * - Perfect for I/O-bound operations (database, HTTP calls, Redis, etc.)
 * 
 * Benefits for Banking Platform:
 * - Database queries: Each query blocks its virtual thread, not platform thread
 * - Redis cache: High-throughput with simple blocking code
 * - Keycloak integration: Token validation doesn't block other requests
 * - Event sourcing: Event loading/saving is naturally I/O-bound
 * - Handle 10,000+ concurrent requests with minimal platform threads
 */
@Configuration
@EnableAsync
public class VirtualThreadConfig {

    /**
     * Virtual thread executor for @Async methods.
     * 
     * Each async call runs on its own virtual thread.
     * Example usage:
     * 
     * @Async
     *        public CompletableFuture<Void> processTransactionAsync(TransactionId
     *        id) {
     *        // This runs on a virtual thread
     *        var transaction = transactionRepository.load(id);
     *        auditService.log(transaction);
     *        return CompletableFuture.completedFuture(null);
     *        }
     */
    @Bean(name = "applicationTaskExecutor")
    public AsyncTaskExecutor applicationTaskExecutor() {
        return new TaskExecutorAdapter(
                Executors.newVirtualThreadPerTaskExecutor());
    }

    /**
     * Configure Tomcat to use virtual threads for HTTP request handling.
     * 
     * This replaces Tomcat's default platform thread pool with virtual threads.
     * Each HTTP request gets its own virtual thread instead of borrowing from a
     * fixed pool.
     * 
     * Note: Spring Boot 3.2+ also supports this via:
     * spring.threads.virtual.enabled=true (in application.yml)
     * 
     * This explicit configuration ensures it's enabled even if the property is
     * missed.
     */
    @Bean
    public TomcatProtocolHandlerCustomizer<?> protocolHandlerVirtualThreadExecutorCustomizer() {
        return protocolHandler -> {
            protocolHandler.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        };
    }
}
