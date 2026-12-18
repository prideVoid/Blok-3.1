package main.java.org.skipass.billing;

import main.java.org.skipass.exception.DuplicateSubscriptionException;
import main.java.org.skipass.exception.InsufficientFundsException;
import main.java.org.skipass.exception.InvalidEmailException;
import main.java.org.skipass.exception.SubscriptionNotFoundException;
import main.java.org.skipass.model.SkiPass;
import main.java.org.skipass.service.NotificationService;

import java.util.HashMap;
import java.util.Map;

public class Billing {

    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$";

    private final NotificationService notificationService;

    // "база данных": ключ — email, значение — подписка
    private final Map<String, SkiPass> database = new HashMap<>();

    private int paidSubscribersCount = 0;
    private double totalRevenue = 0.0;

    public Billing(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("NotificationService не может быть null");
        }
        this.notificationService = notificationService;
    }

    public void registerSubscription(String email, SkiPass sub) throws DuplicateSubscriptionException {
        if (email == null || !email.matches(EMAIL_REGEX)) {
            throw new InvalidEmailException("Некорректный email: '" + email + "'");
        }
        if (sub == null) {
            throw new IllegalArgumentException("Подписка не может быть null");
        }
        if (database.containsKey(email)) {
            throw new DuplicateSubscriptionException("Пользователь с email " + email + " уже зарегистрирован!");
        }
        database.put(email, sub);
    }

    /** Оплата: уведомление уходит на тот же email. */
    public void processPaymentByEmail(String email) throws SubscriptionNotFoundException, InsufficientFundsException {
        processPaymentByEmail(email, email);
    }

    /** Оплата с отдельным контактом для уведомления (например, номер телефона для SMS). */
    public void processPaymentByEmail(String email, String contact)
            throws SubscriptionNotFoundException, InsufficientFundsException {
        SkiPass sub = database.get(email);
        if (sub == null) {
            throw new SubscriptionNotFoundException("Пользователь с email " + email + " не зарегистрирован в SkiPass!");
        }
        double price = sub.calculateBillingPrice();
        sub.charge(price);
        paidSubscribersCount++;
        totalRevenue += price;
        notificationService.sendNotification("Чек на " + price + " руб. Ски-пасс: " + sub.getName(), contact);
    }

    public int getRegisteredCount() {
        return database.size();
    }

    public int getPaidSubscribersCount() {
        return paidSubscribersCount;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public void printStats() {
        System.out.println("           ОТЧЁТ СИСТЕМЫ");
        System.out.println("Зарегистрировано подписок: " + database.size());
        System.out.println("Оплачено подписок: " + paidSubscribersCount);
        System.out.printf("Общая выручка: %.2f руб.%n", totalRevenue);
    }
}
