package com.project.warehouse.dashboard.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// enables the @Scheduled alert jobs and reads AlertProperties
@Configuration
@EnableScheduling
@EnableConfigurationProperties(AlertProperties.class)
public class DashboardConfig {
}
