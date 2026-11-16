package com.wick66d.gamix_spring.store.listing.delivery;

import com.wick66d.gamix_spring.store.DeliveredCodes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
class DeliveredCodesService implements DeliveredCodes {
    private final DeliveryCodeRepository deliveryCodeRepository;

    DeliveredCodesService(DeliveryCodeRepository repository) {
        this.deliveryCodeRepository = repository;
    }

    @Override
    public List<String> codesFor(UUID reservationId) {
        return deliveryCodeRepository.
                findByReservationIdAndStatusOrderByCreatedAtAsc(reservationId, DeliveryCodeStatus.DELIVERED)
                .stream().map(DeliveryCode::getSecret)
                .toList();
    }

}
