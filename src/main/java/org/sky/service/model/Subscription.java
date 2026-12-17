
package org.sky.service.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;

import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;

import java.util.ArrayList;
import java.util.List;
import java.util.ArrayList;
import java.util.List;

@Getter
@ToString
public abstract class Subscription {

    protected String ownerName;
    protected double baseMonthlyPrice;
    protected String planName;

    @Getter(AccessLevel.NONE)
    private final List<PromoCode> appliedPromos = new ArrayList<>();

    public Subscription(String ownerName, double baseMonthlyPrice,
                        String planName) {

        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidSubscriptionException(
                    "Owner name cannot be empty");
        }

        if (!Double.isFinite(baseMonthlyPrice) || baseMonthlyPrice <= 0) {
            throw new InvalidSubscriptionException(
                    "Subscription price must be greater than zero");
        }

        this.ownerName = ownerName;
        this.baseMonthlyPrice = baseMonthlyPrice;
        this.planName = planName;
    }

    public void addPromo(PromoCode promo) {

        if (promo == null) {
            throw new IllegalArgumentException(
                    "Promo code cannot be null");
        }

        appliedPromos.add(promo);
    }

    public List<PromoCode> getAppliedPromos() {
        return new ArrayList<>(appliedPromos);
    }

    private final List<Option> options = new ArrayList<>();

    public void addOption(Option option) {
        if (option == null) {
            throw new IllegalArgumentException("Option cannot be null");
        }

        options.add(option);
    }

    public List<Option> getOptions() {
        return options;
    }

    public abstract double calculateBillingPrice()
            throws PromoCodeExpiredException;
}
