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
}
