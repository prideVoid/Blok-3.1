package main.java.org.skipass.model;

import main.java.org.skipass.exception.InsufficientFundsException;
import main.java.org.skipass.exception.InvalidSubscriptionException;
import main.java.org.skipass.exception.PromoCodeExpiredException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class SkiPass {

    private final String ownerName;
    private String name;
    private double basePrice;
    private final String tariff;
    private double balance = 0.0;

    // вместо одной опции теперь списки
    private final List<InstructorBooking> instructorBookings = new ArrayList<>();
    private final List<PromoCode> appliedPromos = new ArrayList<>();

    public SkiPass(String ownerName, String name, double basePrice, String tariff) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidSubscriptionException("Имя владельца не может быть пустым");
        }
        this.ownerName = ownerName;
        setName(name);
        setBasePrice(basePrice);
        if (tariff == null || tariff.isBlank()) {
            throw new InvalidSubscriptionException("Тариф не может быть пустым");
        }
        if (!tariff.equals("1day") && !tariff.equals("3days") && !tariff.equals("morning")) {
            throw new InvalidSubscriptionException("Неизвестный тариф '" + tariff + "'");
        }
        this.tariff = tariff;
    }

    public SkiPass(String ownerName, String name, double basePrice) {
        this(ownerName, name, basePrice, "1day");
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidSubscriptionException("Название ски-пасса не может быть пустым");
        }
        this.name = name;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        if (basePrice <= 0) {
            throw new InvalidSubscriptionException("Базовая цена должна быть больше 0, получено: " + basePrice);
        }
        this.basePrice = basePrice;
    }

    public String getTariff() {
        return tariff;
    }

    public double getBalance() {
        return balance;
    }

    public List<InstructorBooking> getInstructorBookings() {
        return Collections.unmodifiableList(instructorBookings);
    }

    public List<PromoCode> getAppliedPromos() {
        return Collections.unmodifiableList(appliedPromos);
    }

    // ---------- работа со списками ----------

    /** Добавляет промокод. null -> IllegalArgumentException, просроченный -> PromoCodeExpiredException. */
    public void addPromo(PromoCode promo) throws PromoCodeExpiredException {
        if (promo == null) {
            throw new IllegalArgumentException("Промокод не может быть null");
        }
        promo.checkNotExpired();
        appliedPromos.add(promo);
    }

    public double hireInstructor(Instructor instructor) {
        return hireInstructor(instructor, 1);
    }

    /** Добавляет инструктора на N часов и возвращает новую итоговую цену. */
    public double hireInstructor(Instructor instructor, int hours) {
        instructorBookings.add(new InstructorBooking(instructor, hours));
        return calculateBillingPrice();
    }

    // ---------- деньги ----------

    public void deposit(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма пополнения должна быть больше 0");
        }
        balance += amount;
    }

    public void charge(double amount) throws InsufficientFundsException {
        if (amount > balance) {
            throw new InsufficientFundsException("Недостаточно средств: нужно " + amount + ", на балансе " + balance);
        }
        balance -= amount;
    }

    // ---------- расчёт ----------

    public abstract double calculateBillingPrice();

    protected double getTariffCoefficient() {
        return switch (tariff) {
            case "1day" -> 1.0;
            case "3days" -> 2.4;
            case "morning" -> 0.8;
            default -> throw new InvalidSubscriptionException("Неизвестный тариф '" + tariff + "'");
        };
    }

    /** Сумма по всем заказанным инструкторам. */
    protected double calculateInstructorsCost() {
        double sum = 0.0;
        for (InstructorBooking booking : instructorBookings) {
            sum += booking.getTotalCost();
        }
        return sum;
    }

    /** Последовательно применяет все промокоды к сумме. */
    protected double applyPromos(double amount) {
        double result = amount;
        for (PromoCode promo : appliedPromos) {
            result = result * (1 - promo.getDiscountPercent() / 100.0);
        }
        return result;
    }

    protected static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{owner='" + ownerName + "', name='" + name + "', tariff='" + tariff
                + "', price=" + calculateBillingPrice() + "}";
    }
}
