package com.wick66d.gamix_spring.payout;

import com.wick66d.gamix_spring.exception.IdempotencyKeyException;
import com.wick66d.gamix_spring.exception.PayoutNotAllowedException;
import com.wick66d.gamix_spring.exception.PayoutNotFoundException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.ledger.SellerBalances;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.shared.Currency;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
class PayoutService {
    private final PayoutRepository payoutRepository;
    private final SellerBalances sellerBalances;
    private final PayoutGateway payoutGateway;
    private final SellerEligibility sellerEligibility;
    private final Clock clock;
    private static final BigDecimal MINIMUM_PAYOUT_AMOUNT = new BigDecimal("5.00");

    PayoutService(PayoutRepository payoutRepository, SellerBalances sellerBalances, PayoutGateway payoutGateway, Clock clock,
                  @Value("${gamix.payments.timeout:PT30M}") Duration payoutTimeout, SellerEligibility sellerEligibility) {
        this.payoutRepository = payoutRepository;
        this.sellerBalances = sellerBalances;
        this.payoutGateway = payoutGateway;
        this.clock = clock;
        this.sellerEligibility = sellerEligibility;
    }

    @Transactional
    public PayoutResponse startPayout(UUID sellerId, BigDecimal amount, UUID idempotencyKey) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        if (amount == null) {
            throw new PayoutNotAllowedException("Payout needs to be valid");
        }

        Payout existingPayout = payoutRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existingPayout != null) {
            validateExistingPayout(existingPayout, amount, Currency.DEFAULT, sellerId);
            return PayoutResponse.from(existingPayout);
        }

        if (amount.compareTo(MINIMUM_PAYOUT_AMOUNT) < 0) {
            throw new PayoutNotAllowedException("Payout needs to be bigger than the minimum payout amount");
        }

        Instant now = clock.instant();

        Payout payout = new Payout(
                amount,
                sellerId,
                Currency.DEFAULT,
                payoutGateway.providerName(),
                idempotencyKey,
                now
        );

        payoutRepository.saveAndFlush(payout);

        sellerBalances.hold(payout.getId(), payout.getAmount(), payout.getSellerId(), payout.getCurrency());


        PayoutGatewayRequest gatewayRequest = new PayoutGatewayRequest(
                payout.getId(),
                payout.getSellerId(),
                payout.getAmount()
        );

        PayoutGatewaySession session = payoutGateway.createSession(gatewayRequest);

        payout.startProcessing(session.providerPayoutId(), now);

        return PayoutResponse.from(payout);
    }

    @Transactional
    public PayoutResponse captureMockPayout(String providerPayoutId, UUID sellerId) {
        Payout payout = getProvidedPayout("MOCK", providerPayoutId);

        verifySeller(payout, sellerId);

        if (payout.getStatus() == PayoutStatus.COMPLETED) {
            return PayoutResponse.from(payout);
        }

        Instant capturedAt = clock.instant();

        payout.markCompleted(capturedAt);
        sellerBalances.settle(payout.getId(), payout.getAmount(), payout.getSellerId(), payout.getCurrency());

        return PayoutResponse.from(payout);
    }

    @Transactional
    public PayoutResponse failMockPayout(String providerPayoutId, UUID sellerId, String failureReason) {
        Payout payout = getProvidedPayout("MOCK", providerPayoutId);

        verifySeller(payout, sellerId);

        if (payout.getStatus() == PayoutStatus.FAILED) {
            return PayoutResponse.from(payout);
        }

        Instant failedAt = clock.instant();

        payout.markFailed(failureReason, failedAt);
        sellerBalances.release(payout.getId(), payout.getAmount(), payout.getSellerId(), payout.getCurrency());

        return PayoutResponse.from(payout);
    }

    private Payout getProvidedPayout(String provider, String providedPayoutId) {
        return payoutRepository.findByProviderPayoutIdAndProvider(providedPayoutId, provider).orElseThrow(() ->
                new PayoutNotFoundException("Payout hasn't been found"));
    }

    private void verifySeller(Payout payout, UUID sellerId) {
        if (!payout.getSellerId().equals(sellerId)) {
            throw new UnauthorizedException("This payout belongs to another seller");
        }
    }

    private void validateExistingPayout(Payout payout, BigDecimal amount, Currency currency, UUID sellerId) {

        boolean sameAmount = payout.getAmount().compareTo(amount) == 0;
        boolean sameSeller = payout.getSellerId().equals(sellerId);
        boolean sameCurrency = payout.getCurrency().equals(currency);


        if (!sameAmount || !sameSeller || !sameCurrency) {
            throw new IdempotencyKeyException("Idempotency key belongs to another payout");
        }
    }
}
