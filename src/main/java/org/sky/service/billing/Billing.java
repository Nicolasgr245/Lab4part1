package org.sky.service.billing;

import org.sky.service.exception.*;
import org.sky.service.model.Subscription;
import org.sky.service.repository.SubscriptionRepository;
import org.sky.service.service.EmailNotification;
import org.sky.service.service.NotificationService;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class Billing {

    private final SubscriptionRepository repository;
    private final Map<String, Double> balances = new HashMap<>();

    private final NotificationService notificationService;

    // Normal program constructor
    public Billing() {
        this(
                new SubscriptionRepository(),
                new EmailNotification()
        );
    }

    // Keep compatibility with previous labs
    public Billing(NotificationService notificationService) {
        this(
                new SubscriptionRepository(),
                notificationService
        );
    }

    // Useful for repository tests
    public Billing(SubscriptionRepository repository) {
        this(
                repository,
                new EmailNotification()
        );
    }

    // Dependency Injection
    public Billing(
            SubscriptionRepository repository,
            NotificationService notificationService
    ) {

        this.repository =
                Objects.requireNonNull(repository);

        this.notificationService =
                Objects.requireNonNull(notificationService);

        this.repository.initDatabase();
    }

    // Validate and normalize email
    private String validateEmail(String email) {

        if (email == null ||
                !email.matches(
                        "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
                )) {

            throw new InvalidEmailException(
                    "Invalid email: " + email
            );
        }

        return email.toLowerCase(Locale.ROOT);
    }

    // Register a subscription
    public void registerSubscription(
            String email,
            Subscription sub
    ) throws DuplicateSubscriptionException {

        String validatedEmail = validateEmail(email);

        if (sub == null) {
            throw new IllegalArgumentException(
                    "Subscription cannot be null"
            );
        }

        if (repository.findByEmail(validatedEmail).isPresent()) {

            throw new DuplicateSubscriptionException(
                    "Email already registered: " + validatedEmail
            );
        }

        repository.save(validatedEmail, sub);

        balances.put(validatedEmail, 0.0);

        System.out.println(
                "Subscription registered: " + validatedEmail
        );
    }

    public void registerSubscription(
            String email,
            String phone,
            Subscription sub
    ) throws DuplicateSubscriptionException {

        String validatedEmail = validateEmail(email);

        if (sub == null) {
            throw new IllegalArgumentException(
                    "Subscription cannot be null"
            );
        }

        if (repository.findByEmail(validatedEmail).isPresent()) {
            throw new DuplicateSubscriptionException(
                    "Email already registered: " + validatedEmail
            );
        }

        repository.save(validatedEmail, phone, sub);

        balances.put(validatedEmail, 0.0);

        System.out.println(
                "Subscription registered: " + validatedEmail
        );
    }

    // Add money to an account
    public void addFunds(
            String email,
            double amount
    ) throws SubscriptionNotFoundException {

        String validatedEmail = validateEmail(email);

        if (repository.findByEmail(validatedEmail).isEmpty()) {

            throw new SubscriptionNotFoundException(
                    "Subscription not found: " + validatedEmail
            );
        }

        if (!Double.isFinite(amount) || amount <= 0) {

            throw new IllegalArgumentException(
                    "Invalid amount"
            );
        }

        double newBalance =
                balances.getOrDefault(validatedEmail, 0.0)
                        + amount;

        balances.put(
                validatedEmail,
                newBalance
        );

        System.out.println(
                "Funds added: " + amount + " RUB"
        );
    }

    // Process payment
    public void processPaymentByEmail(
            String email
    ) throws SubscriptionNotFoundException,
            InsufficientFundsException,
            PromoCodeExpiredException {

        String validatedEmail = validateEmail(email);

        Subscription sub =
                repository.findByEmail(validatedEmail)
                        .orElseThrow(() ->
                                new SubscriptionNotFoundException(
                                        "Subscription not found: "
                                                + validatedEmail
                                )
                        );

        double price =
                sub.calculateBillingPrice();

        double balance =
                balances.getOrDefault(
                        validatedEmail,
                        0.0
                );

        if (balance < price) {

            throw new InsufficientFundsException(
                    "Insufficient funds. Required: "
                            + price
                            + " RUB. Available: "
                            + balance
                            + " RUB"
            );
        }

        balances.put(
                validatedEmail,
                balance - price
        );

        System.out.println(
                "Payment successful: "
                        + price
                        + " RUB"
        );

        notificationService.sendNotification(
                validatedEmail,
                "Payment completed for plan: "
                        + sub.getPlanName()
        );
    }

    // Get account balance
    public double getBalance(
            String email
    ) throws SubscriptionNotFoundException {

        String validatedEmail = validateEmail(email);

        if (repository.findByEmail(validatedEmail).isEmpty()) {

            throw new SubscriptionNotFoundException(
                    "Subscription not found: "
                            + validatedEmail
            );
        }

        return balances.getOrDefault(
                validatedEmail,
                0.0
        );
    }

    // Find subscription
    public Subscription getSubscriptionByEmail(
            String email
    ) throws SubscriptionNotFoundException {

        String validatedEmail = validateEmail(email);

        return repository.findByEmail(validatedEmail)
                .orElseThrow(() ->
                        new SubscriptionNotFoundException(
                                "Subscription not found: "
                                        + validatedEmail
                        )
                );
    }

    // Find VIP clients using Stream API
    public List<Subscription> findVipClients(
            double minimumPrice
    ) {

        if (!Double.isFinite(minimumPrice)
                || minimumPrice < 0) {

            throw new IllegalArgumentException(
                    "Invalid minimum price"
            );
        }

        return repository.findAll()
                .stream()
                .filter(sub ->
                        calculatePriceForAnalytics(sub)
                                > minimumPrice)
                .toList();
    }

    // Calculate total subscription value
    public double calculateTotalRevenue() {

        return repository.findAll()
                .stream()
                .mapToDouble(
                        this::calculatePriceForAnalytics
                )
                .sum();
    }

    // Count subscriptions by plan
    public long countSubscriptionsByPlan(
            String planName
    ) {

        if (planName == null
                || planName.isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid plan name"
            );
        }

        return repository.findAll()
                .stream()
                .filter(sub ->
                        sub.getPlanName()
                                .equalsIgnoreCase(
                                        planName.trim()
                                ))
                .count();
    }

    // Name used in laboratory specification
    public long countByPlan(String planName) {

        return countSubscriptionsByPlan(
                planName
        );
    }

    // Helper method for analytics
    private double calculatePriceForAnalytics(
            Subscription sub
    ) {

        try {

            return sub.calculateBillingPrice();

        } catch (PromoCodeExpiredException e) {

            throw new IllegalStateException(
                    "Cannot calculate price for "
                            + sub.getOwnerName()
                            + ": "
                            + e.getMessage(),
                    e
            );
        }
    }
    public boolean hasSubscriptions() {
        return !repository.findAll().isEmpty();
    }

    public int getSubscriptionCount() {
        return repository.findAll().size();
    }
}