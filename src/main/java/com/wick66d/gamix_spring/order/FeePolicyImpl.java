package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidFeeDetailsException;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.CategoryType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
class FeePolicyImpl implements FeePolicy {
    private final FeeProperties feeProperties;

    FeePolicyImpl(FeeProperties feeProperties) {
        this.feeProperties = feeProperties;
    }

    @Override
    public FeeQuote calculateFeeDetails(Long quantity, CategoryType categoryType,
                                        BigDecimal lineTotal, PaymentMethod paymentMethod, Currency currency) {

        if (quantity == null || quantity < 1 || categoryType == null || lineTotal == null || paymentMethod == null) {
            throw new InvalidFeeDetailsException("Missing or invalid fee calculation arguments");
        }
        if (currency != Currency.DEFAULT) {
            throw new InvalidFeeDetailsException("Currency must be EUR");
        }
        FeeRate rate = feeProperties.commission().get(categoryType);
        if (rate == null) {
            throw new InvalidFeeDetailsException("No commission rate configured for " + categoryType);
        }

        BigDecimal percentageRate = rate.percentageRate();
        BigDecimal fixedRate = rate.fixedRate();

        FeeRate buyerRate = (paymentMethod == PaymentMethod.BALANCE) ? new FeeRate(BigDecimal.ZERO, BigDecimal.ZERO) : feeProperties.buyer();

        int scale = java.util.Currency.getInstance(currency.name()).getDefaultFractionDigits();

        BigDecimal commission = calculateSellerFee(quantity, lineTotal, percentageRate, fixedRate, scale);
        BigDecimal sellerNet = lineTotal.subtract(commission);

        BigDecimal buyerFee = (paymentMethod == PaymentMethod.BALANCE) ? BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
                : calculateFee(lineTotal, buyerRate.percentageRate(), buyerRate.fixedRate(), scale);

        BigDecimal total = lineTotal.add(buyerFee);

        if (sellerNet.signum() <= 0) {
            throw new InvalidFeeDetailsException("Seller net can't be negative or 0");
        }

        return new FeeQuote(lineTotal, buyerFee, commission, sellerNet, total, rate, buyerRate);
    }

    private BigDecimal calculateFee(BigDecimal lineTotal, BigDecimal percentageRate, BigDecimal fixedRate, int scale) {
        return (lineTotal.multiply(percentageRate)).add(fixedRate).setScale(scale, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateSellerFee(Long quantity, BigDecimal lineTotal, BigDecimal percentageRate, BigDecimal fixedRate, int scale) {
        return (lineTotal.multiply(percentageRate)).add(BigDecimal.valueOf(quantity).multiply(fixedRate)).setScale(scale, RoundingMode.HALF_UP);
    }
}
