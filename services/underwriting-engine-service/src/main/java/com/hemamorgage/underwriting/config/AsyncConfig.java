package com.hemamorgage.underwriting.config;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AsyncConfig {

    @Bean(name = "underwritingExecutor", destroyMethod = "close")
    public java.util.concurrent.ExecutorService underwritingExecutor() {
        // Java 21 virtual-thread-per-task executor for I/O-bound credit/collateral checks
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    public Executor taskExecutor(java.util.concurrent.ExecutorService underwritingExecutor) {
        return underwritingExecutor;
    }
}