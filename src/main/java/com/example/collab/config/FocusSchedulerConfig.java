package com.example.collab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class FocusSchedulerConfig {

    @Bean(destroyMethod = "shutdownNow")
    public ScheduledExecutorService focusScheduler() {
        return Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "focus-broadcast");
            thread.setDaemon(true);
            return thread;
        });
    }
}
