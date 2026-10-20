package com.wick66d.gamix_spring.search.rebuild;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "gamix.search.startup-sync.enabled",
        havingValue = "true",
        matchIfMissing = true
)
@RequiredArgsConstructor
public class SearchStartupSync {
    private final SearchProjectionRebuilder searchProjectionRebuilder;


    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        searchProjectionRebuilder.rebuildAll();
    }
}
