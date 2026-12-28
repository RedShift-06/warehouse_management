package com.project.warehouse.dashboard.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AlertScheduler {

    private static final Logger log = LoggerFactory.getLogger(AlertScheduler.class);

    private final AlertService alertService;

    public AlertScheduler(AlertService alertService) {
        this.alertService = alertService;
    }

    // every day at 6:00 by default
    @Scheduled(cron = "${warehouse.alerts.daily-cron:0 0 6 * * *}")
    public void dailyChecks() {
        int created = alertService.checkLowStock() + alertService.checkExpiringLots();
        log.info("Daily alert check: {} new alert(s)", created);
    }

    // trucks are checked more often (every 15 min by default)
    @Scheduled(fixedDelayString = "${warehouse.alerts.truck-check-delay:PT15M}")
    public void truckChecks() {
        int created = alertService.checkWaitingTrucks();
        if (created > 0) {
            log.info("Truck alert check: {} new alert(s)", created);
        }
    }
}
