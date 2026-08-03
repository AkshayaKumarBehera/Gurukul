package com.gurukul.comms.sender;

/**
 * Provider-agnostic send API. Exactly one implementation is active at a
 * time, chosen by {@code gurukul.notifications.provider}:
 * {@link LocalDevNotificationSender} (default — Mailpit SMTP + logged SMS)
 * or {@link AwsNotificationSender} (opt-in — real SES v2 / SNS).
 */
public interface NotificationSender {

    SendResult sendEmail(String toAddress, String subject, String body);

    SendResult sendSms(String toPhoneNumber, String body);

    record SendResult(boolean success, String providerMessageId, String errorMessage) {
    }
}
