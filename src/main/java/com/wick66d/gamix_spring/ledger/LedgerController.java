package com.wick66d.gamix_spring.ledger;

import com.wick66d.gamix_spring.shared.Currency;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;


@RestController
@RequestMapping("/balance")
class LedgerController {
    private final SellerBalanceService sellerBalanceService;

    public LedgerController(SellerBalanceService sellerBalanceService) {
        this.sellerBalanceService = sellerBalanceService;
    }

    @GetMapping()
    public ResponseEntity<SellerBalanceResponse> getSellerBalances(@AuthenticationPrincipal Jwt jwt) {
        UUID sellerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(sellerBalanceService.getBalances(sellerId, Currency.DEFAULT));
    }

}
