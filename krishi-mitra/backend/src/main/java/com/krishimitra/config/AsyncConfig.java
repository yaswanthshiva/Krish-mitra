package com.krishimitra.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AsyncConfig {
    /** Agents run in parallel on virtual threads (Java 21). */
    @Bean(destroyMethod = "shutdown")
    ExecutorService agentExecutor() { return Executors.newVirtualThreadPerTaskExecutor(); }
}
