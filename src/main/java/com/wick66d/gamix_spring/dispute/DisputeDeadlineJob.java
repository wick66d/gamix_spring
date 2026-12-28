package com.wick66d.gamix_spring.dispute;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@AllArgsConstructor
public class DisputeDeadlineJob {
    private final DisputeService disputeService;

    @Scheduled(fixedDelayString = "${gamix.disputes.deadline-scan-ms:60000}")
    public void closeUnansweredDisputes() {
        for (UUID id : disputeService.findUnansweredDisputes()) {
            try {
                disputeService.closeUnanswered(id);
            } catch (RuntimeException ex) {
                log.error("Failed to close unanswered dispute {}", id, ex);
            }
        }
    }
}
