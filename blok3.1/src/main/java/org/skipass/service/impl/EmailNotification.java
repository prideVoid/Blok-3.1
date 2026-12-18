package main.java.org.skipass.service.impl;

import main.java.org.skipass.exception.InvalidEmailException;
import main.java.org.skipass.service.NotificationService;

public class EmailNotification implements NotificationService {

    @Override
    public void sendNotification(String message, String recipient) {
        if (recipient == null || !recipient.contains("@") || !recipient.contains(".")) {
            throw new InvalidEmailException("Некорректный адрес для письма: '" + recipient + "'");
        }
        System.out.println("[EMAIL] На адрес " + recipient + " отправлено письмо: " + message);
    }
}
