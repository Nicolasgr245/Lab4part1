package org.sky.service;

import net.datafaker.Faker;

import org.sky.service.billing.Billing;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.model.*;
import org.sky.service.service.EmailNotification;
import org.sky.service.service.SmsNotification;

import java.time.LocalDate;
import java.util.Random;

public class Main {

    public static void main(String[] args) {

        System.out.println("SKYSERVICE");

        Billing billing = new Billing();

        if (!billing.hasSubscriptions()) {

            System.out.println();
            System.out.println("Database is empty");
            System.out.println("FIRST RUN: generating users...");

            generateUsers(billing, 30);

        } else {

            // SECOND RUN
            System.out.println();
            System.out.println("Database already contains data");
            System.out.println("SECOND RUN: users were loaded from H2");
            System.out.println("No new users were generated");
        }

        showStatistics(billing);

        demonstrateExceptions();

        demonstrateNotifications();

        System.out.println();
        System.out.println("Program finished successfully");
    }

    private static void generateUsers(
            Billing billing,
            int count
    ) {

        Faker faker = new Faker();
        Random random = new Random();

        String[] plans = {
                "BASIC",
                "PREMIUM",
                "BUSINESS"
        };

        double[] prices = {
                500.0,
                750.0,
                1000.0
        };

        int created = 0;

        for (int i = 1; i <= count; i++) {

            try {

                String name =
                        faker.name().fullName();

                String email = "user" + i + "@skyservice.com";

                String phone = faker.phoneNumber().cellPhone();

                int planIndex = random.nextInt(plans.length);

                String plan = plans[planIndex];

                double price = prices[planIndex];

                Subscription subscription;

                if (i % 5 == 0) {

                    int licenses = random.nextInt(5) + 2;

                    subscription = new CorporateSubscription(name, price, plan, licenses
                            );

                } else {

                    subscription =
                            new UserSubscription(
                                    name,
                                    price,
                                    plan
                            );
                }

                // Add options
                subscription.addOption(
                        new Option(
                                "4K",
                                100.0
                        )
                );

                if (i % 3 == 0) {

                    subscription.addOption(
                            new Option(
                                    "No Ads",
                                    50.0
                            )
                    );
                }

                // Add promo to some subscriptions
                if (i % 4 == 0) {

                    PromoCode promo =
                            new PromoCode(
                                    "PROMO" + i,
                                    10.0,
                                    LocalDate.now()
                                            .plusYears(1)
                            );

                    subscription.addPromo(promo);
                }

                billing.registerSubscription(
                        email,
                        phone,
                        subscription
                );

                created++;

            } catch (Exception e) {

                System.out.println(
                        "User was not added: "
                                + e.getMessage()
                );
            }
        }

        System.out.println();
        System.out.println(
                "Generation completed!"
        );

        System.out.println(
                "Users created: " + created
        );
    }

    private static void showStatistics(
            Billing billing
    ) {

        System.out.println();
        System.out.println(
                "===== DATABASE STATISTICS ====="
        );

        System.out.println(
                "Subscriptions in database: "
                        + billing.getSubscriptionCount()
        );

        System.out.printf(
                "Total subscription value: %.2f RUB%n",
                billing.calculateTotalRevenue()
        );

        System.out.println(
                "BASIC: "
                        + billing.countByPlan("BASIC")
        );

        System.out.println(
                "PREMIUM: "
                        + billing.countByPlan("PREMIUM")
        );

        System.out.println(
                "BUSINESS: "
                        + billing.countByPlan("BUSINESS")
        );

        System.out.println(
                "VIP clients (> 600 RUB): "
                        + billing.findVipClients(600)
                        .size()
        );
    }

    private static void demonstrateExceptions() {

        System.out.println();
        System.out.println(
                "===== EXCEPTION DEMONSTRATION ====="
        );

        try {

            new UserSubscription(
                    "Invalid User",
                    -500,
                    "BASIC"
            );

        } catch (InvalidSubscriptionException e) {

            System.out.println(
                    "Expected error: "
                            + e.getMessage()
            );
        }
    }

    private static void demonstrateNotifications() {

        System.out.println();
        System.out.println(
                "===== NOTIFICATIONS ====="
        );

        EmailNotification email =
                new EmailNotification();

        SmsNotification sms =
                new SmsNotification();

        email.sendNotification(
                "demo@skyservice.com",
                "SkyService database is working."
        );

        sms.sendNotification(
                "+79991234567",
                "SkyService Lab 4.1 completed."
        );
    }
}