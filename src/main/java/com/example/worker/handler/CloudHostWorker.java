package com.example.worker.handler;

import org.camunda.bpm.client.spring.annotation.ExternalTaskSubscription;
import org.camunda.bpm.client.task.ExternalTask;
import org.camunda.bpm.client.task.ExternalTaskHandler;
import org.camunda.bpm.client.task.ExternalTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Configuration
public class CloudHostWorker {

    private static final Logger log = LoggerFactory.getLogger(CloudHostWorker.class);

    /**
     * Topic: create-host
     */
    @Configuration
    @ExternalTaskSubscription("create-host")
    public class CreateHostHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostName = task.getVariable("hostName");
            if (hostName == null) hostName = "default-host";
            
            String hostId = UUID.randomUUID().toString();
            log.info(">>> [Task: Create Host] Creating cloud host: {} (ID: {})", hostName, hostId);
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("hostId", hostId);
            variables.put("status", "CREATED");
            
            service.complete(task, variables);
            log.info(">>> [Task: Create Host] Completed. hostId={} passed to process.", hostId);
        }
    }

    /**
     * Topic: start-host
     */
    @Configuration
    @ExternalTaskSubscription("start-host")
    public class StartHostHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            log.info(">>> [Task: Power On] Powering on host: {}", hostId);
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("status", "RUNNING");
            
            service.complete(task, variables);
            log.info(">>> [Task: Power On] Completed. status=RUNNING");
        }
    }

    /**
     * Topic: stop-host
     */
    @Configuration
    @ExternalTaskSubscription("stop-host")
    public class StopHostHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            log.info(">>> [Task: Power Off] Powering off host: {}", hostId);
            
            Map<String, Object> variables = new HashMap<>();
            variables.put("status", "STOPPED");
            
            service.complete(task, variables);
            log.info(">>> [Task: Power Off] Completed. status=STOPPED");
        }
    }

    /**
     * Topic: check-status
     */
    @Configuration
    @ExternalTaskSubscription("check-status")
    public class CheckStatusHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            String status = task.getVariable("status");
            log.info(">>> [Task: Check Status] Host ID: {}, Current Status: {}", hostId, status);
            
            service.complete(task);
            log.info(">>> [Task: Check Status] Inspection complete.");
        }
    }

    /**
     * Topic: prepare-roaming
     * Prepare the host for roaming migration
     */
    @Configuration
    @ExternalTaskSubscription("prepare-roaming")
    public class PrepareRoamingHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            log.info(">>> [Task: Prepare Roaming] Preparing host {} for migration", hostId);
            
            try {
                // Simulate preparation steps
                Thread.sleep(500);
                
                Map<String, Object> variables = new HashMap<>();
                variables.put("preparationStatus", "READY");
                variables.put("sourceHost", hostId);
                
                service.complete(task, variables);
                log.info(">>> [Task: Prepare Roaming] Host {} is ready for migration", hostId);
            } catch (Exception e) {
                log.error(">>> [Task: Prepare Roaming] Preparation failed for host {}: {}", hostId, e.getMessage());
                service.handleFailure(task, e, 2, 5000);
            }
        }
    }

    /**
     * Topic: migrate-roaming
     * Migrate data to target host (supports 3 retries on failure)
     */
    @Configuration
    @ExternalTaskSubscription("migrate-roaming")
    public class MigrateRoamingHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            Integer retryCount = task.getRetries() != null ? task.getRetries() : 3;
            
            log.info(">>> [Task: Migrate Roaming] Migrating data from host {} (Remaining retries: {})", hostId, retryCount);
            
            try {
                // Simulate data migration with potential failure
                // In real scenario, this would connect to actual infrastructure
                if (Math.random() < 0.3 && retryCount > 0) {
                    throw new Exception("Network timeout during data transfer");
                }
                
                Thread.sleep(1000);
                
                Map<String, Object> variables = new HashMap<>();
                variables.put("migrationStatus", "DATA_MIGRATED");
                variables.put("targetHost", "host-" + UUID.randomUUID().toString().substring(0, 8));
                variables.put("dataSize", "50GB");
                
                service.complete(task, variables);
                log.info(">>> [Task: Migrate Roaming] Data migration completed for host {}", hostId);
            } catch (Exception e) {
                log.warn(">>> [Task: Migrate Roaming] Migration failed (attempt {}): {}", 4 - retryCount, e.getMessage());
                
                if (retryCount > 1) {
                    // Retry with 5 second delay
                    service.handleFailure(task, e, retryCount - 1, 5000);
                    log.info(">>> [Task: Migrate Roaming] Scheduled retry for host {} in 5 seconds", hostId);
                } else {
                    // Final failure
                    log.error(">>> [Task: Migrate Roaming] All retries exhausted for host {}", hostId);
                    Map<String, Object> errorVariables = new HashMap<>();
                    errorVariables.put("migrationStatus", "FAILED");
                    errorVariables.put("errorMessage", e.getMessage());
                    service.complete(task, errorVariables);
                }
            }
        }
    }

    /**
     * Topic: switch-roaming
     * Switch network and services to new host
     */
    @Configuration
    @ExternalTaskSubscription("switch-roaming")
    public class SwitchRoamingHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            String targetHost = task.getVariable("targetHost");
            log.info(">>> [Task: Switch Roaming] Switching network from {} to {}", hostId, targetHost);
            
            try {
                Thread.sleep(800);
                
                Map<String, Object> variables = new HashMap<>();
                variables.put("networkStatus", "SWITCHED");
                variables.put("serviceStatus", "RUNNING");
                
                service.complete(task, variables);
                log.info(">>> [Task: Switch Roaming] Network and services switched successfully");
            } catch (Exception e) {
                log.error(">>> [Task: Switch Roaming] Failed to switch services: {}", e.getMessage());
                service.handleFailure(task, e, 2, 5000);
            }
        }
    }

    /**
     * Topic: verify-roaming
     * Verify the migration was successful
     */
    @Configuration
    @ExternalTaskSubscription("verify-roaming")
    public class VerifyRoamingHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            String targetHost = task.getVariable("targetHost");
            log.info(">>> [Task: Verify Roaming] Verifying migration from {} to {}", hostId, targetHost);
            
            try {
                Thread.sleep(600);
                
                // Simulate verification checks
                boolean healthCheckPassed = true;
                boolean dataIntegrityPassed = true;
                boolean servicesPassed = true;
                
                Map<String, Object> variables = new HashMap<>();
                variables.put("healthCheck", healthCheckPassed ? "PASSED" : "FAILED");
                variables.put("dataIntegrity", dataIntegrityPassed ? "VERIFIED" : "CORRUPTED");
                variables.put("servicesRunning", servicesPassed ? "ALL_RUNNING" : "SOME_FAILED");
                variables.put("migrationSuccess", healthCheckPassed && dataIntegrityPassed && servicesPassed);
                
                service.complete(task, variables);
                log.info(">>> [Task: Verify Roaming] Verification completed. Migration Success: {}", 
                    healthCheckPassed && dataIntegrityPassed && servicesPassed);
            } catch (Exception e) {
                log.error(">>> [Task: Verify Roaming] Verification failed: {}", e.getMessage());
                service.handleFailure(task, e, 2, 5000);
            }
        }
    }

    /**
     * Topic: rollback-roaming
     * Rollback the migration if verification fails
     */
    @Configuration
    @ExternalTaskSubscription("rollback-roaming")
    public class RollbackRoamingHandler implements ExternalTaskHandler {
        @Override
        public void execute(ExternalTask task, ExternalTaskService service) {
            String hostId = task.getVariable("hostId");
            String targetHost = task.getVariable("targetHost");
            log.info(">>> [Task: Rollback Roaming] Rolling back migration from {} back to {}", targetHost, hostId);
            
            try {
                Thread.sleep(1000);
                
                Map<String, Object> variables = new HashMap<>();
                variables.put("rollbackStatus", "COMPLETED");
                variables.put("originalHostRestored", true);
                
                service.complete(task, variables);
                log.info(">>> [Task: Rollback Roaming] Rollback completed. Host {} has been restored", hostId);
            } catch (Exception e) {
                log.error(">>> [Task: Rollback Roaming] Rollback failed: {}", e.getMessage());
                service.handleFailure(task, e, 2, 5000);
            }
        }
    }
}
