package main.java.org.skipass;

import main.java.org.skipass.billing.Billing;
import main.java.org.skipass.exception.DuplicateSubscriptionException;
import main.java.org.skipass.exception.InsufficientFundsException;
import main.java.org.skipass.exception.InvalidEmailException;
import main.java.org.skipass.exception.InvalidPromoCodeException;
import main.java.org.skipass.exception.InvalidSubscriptionException;
import main.java.org.skipass.exception.PromoCodeExpiredException;
import main.java.org.skipass.exception.SubscriptionNotFoundException;
import main.java.org.skipass.model.CorporateSubscription;
import main.java.org.skipass.model.Instructor;
import main.java.org.skipass.model.PromoCode;
import main.java.org.skipass.model.UserSubscription;
import main.java.org.skipass.service.impl.EmailNotification;
import main.java.org.skipass.service.impl.SmsNotification;

import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {
        Billing billing = new Billing(new EmailNotification());
        Instructor pasha = new Instructor("Pasha", 1000.0);

        // ---------- заполнение "базы данных" ----------
        try {
            UserSubscription ivan = new UserSubscription("Ivan", "Day Pass", 3000.0, "1day");
            ivan.hireInstructor(pasha, 2);
            ivan.addPromo(new PromoCode("WINTER10", 10, LocalDate.now().plusMonths(1)));
            ivan.deposit(10000);

            CorporateSubscription corp = new CorporateSubscription("Company", "Corporate 3days", 3000.0, "3days", 5);
            corp.hireInstructor(pasha);
            corp.deposit(50000);

            UserSubscription bob = new UserSubscription("Bob", "Morning Pass", 2000.0, "morning");
            bob.addPromo(new PromoCode("SKI5", 5, LocalDate.now().plusDays(10)));
            bob.addPromo(new PromoCode("FRIEND15", 15, LocalDate.now().plusDays(10)));
            bob.hireInstructor(new Instructor("Anna", 800.0), 1);
            bob.deposit(100); // специально мало — для сценария с нехваткой средств

            billing.registerSubscription("ivan@mail.com", ivan);
            billing.registerSubscription("corp@company.com", corp);
            billing.registerSubscription("bob@mail.com", bob);
        } catch (PromoCodeExpiredException | DuplicateSubscriptionException e) {
            System.out.println("Ошибка при заполнении базы: " + e.getMessage());
        }
        System.out.println("В базе подписок: " + billing.getRegisteredCount());
        System.out.println();

        // ---------- Сценарий 1: успех ----------
        System.out.println("=== Сценарий 1: успешная оплата ===");
        try {
            billing.processPaymentByEmail("ivan@mail.com");
            billing.processPaymentByEmail("corp@company.com");
        } catch (SubscriptionNotFoundException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } finally {
            System.out.println("[finally] Платёжная операция завершена");
        }

        // ---------- Сценарий 2: проверяемое исключение ----------
        System.out.println("\n=== Сценарий 2: несуществующий email ===");
        try {
            billing.processPaymentByEmail("fake@mail.com");
        } catch (SubscriptionNotFoundException e) {
            System.out.println("Перехвачено SubscriptionNotFoundException: " + e.getMessage());
        } catch (InsufficientFundsException e) {
            System.out.println("Перехвачено InsufficientFundsException: " + e.getMessage());
        }
        System.out.println("Программа продолжает работу.");

        // ---------- Сценарий 3: непроверяемое исключение ----------
        System.out.println("\n=== Сценарий 3: отрицательная цена ===");
        try {
            new UserSubscription("Test", "Bad", -500.0, "1day");
        } catch (InvalidSubscriptionException e) {
            System.out.println("Перехвачено InvalidSubscriptionException: " + e.getMessage());
        }

        // ---------- Дополнительные проверки ----------
        System.out.println("\n=== Дополнительно: остальные исключения ===");
        try {
            billing.processPaymentByEmail("bob@mail.com");
        } catch (SubscriptionNotFoundException | InsufficientFundsException e) {
            System.out.println("InsufficientFunds: " + e.getMessage());
        }

        try {
            billing.registerSubscription("ivan@mail.com", new UserSubscription("Ivan2", "Copy", 100.0));
        } catch (DuplicateSubscriptionException e) {
            System.out.println("Duplicate: " + e.getMessage());
        }

        try {
            billing.registerSubscription("some-email", new UserSubscription("Ivan3", "Copy", 100.0));
        } catch (InvalidEmailException | DuplicateSubscriptionException e) {
            System.out.println("InvalidEmail: " + e.getMessage());
        }

        try {
            new UserSubscription("Old", "Old promo", 100.0).addPromo(new PromoCode("OLD", 10, LocalDate.now().minusDays(1)));
        } catch (PromoCodeExpiredException e) {
            System.out.println("PromoExpired: " + e.getMessage());
        }

        try {
            new PromoCode("BAD CODE", 150, LocalDate.now().plusDays(1));
        } catch (InvalidPromoCodeException e) {
            System.out.println("InvalidPromo: " + e.getMessage());
        }

        try {
            new CorporateSubscription("Corp", "Bad", 1000.0, "1day", 0);
        } catch (InvalidSubscriptionException e) {
            System.out.println("InvalidSubscription: " + e.getMessage());
        }

        // ---------- Billing с SMS ----------
        System.out.println("\n=== Billing с SMS ===");
        Billing smsBilling = new Billing(new SmsNotification());
        try {
            UserSubscription anna = new UserSubscription("Anna", "Day Pass", 3000.0);
            anna.deposit(5000);
            smsBilling.registerSubscription("anna@mail.com", anna);
            smsBilling.processPaymentByEmail("anna@mail.com", "+79117197399");
        } catch (DuplicateSubscriptionException | SubscriptionNotFoundException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println();
        billing.printStats();
    }
}
