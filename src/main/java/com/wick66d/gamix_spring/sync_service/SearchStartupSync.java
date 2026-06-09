package com.wick66d.gamix_spring.sync_service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SearchStartupSync {
    private final SearchSyncService searchSyncService;

//    run this logic when the app is fully built
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady(){
        searchSyncService.syncAll();
    }
}
