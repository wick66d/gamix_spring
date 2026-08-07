package com.wick66d.gamix_spring.sync;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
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
    private final SearchSyncService searchSyncService;

//    run this logic when the app is fully built
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady(){
        searchSyncService.syncAll();
    }
}
