package com.gurukul.comms.sender;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Local-dev default sender (active with no special config needed — see the
 * {@code matchIfMissing = true} below). Email goes out over real SMTP to a
 * Mailpit catcher container using Spring's {@link JavaMailSender}, configured
 * via {@code spring.mail.host}/{@code spring.mail.port} (defaulting to
 * {@code localhost:1025}, Mailpit's default SMTP port; its web UI is on
 * 8025). Mailpit itself is wired into docker-compose by the orchestrator
 * separately, not here.
 *
 * <p>SMS has no good local emulator, so this just logs at INFO and returns a
 * synthetic success result — exactly what {@code NotificationLogConsumer}
 * (the log-only stand-in this service replaces) already did as its one
 * channel, kept here rather than invented anew.
 */
@Slf4j
@Component
@Primary
@ConditionalOnProperty(prefix = "gurukul.notifications", name = "provider", havingValue = "local", matchIfMissing = true)
@RequiredArgsConstructor
public class LocalDevNotificationSender implements NotificationSender {

    private final JavaMailSender javaMailSender;

    @Override
    public SendResult sendEmail(String toAddress, String subject, String body) {
        try {
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setTo(toAddress);
            helper.setSubject(subject);
            helper.setText(body, false);
            javaMailSender.send(message);

            String syntheticMessageId = "local-dev-" + UUID.randomUUID();
            log.info("[local-dev-mail] Sent to Mailpit: to={} subject={} messageId={}",
                    toAddress, subject, syntheticMessageId);
            return new SendResult(true, syntheticMessageId, null);
        } catch (Exception e) {
            log.error("[local-dev-mail] Failed to send via Mailpit SMTP to {}", toAddress, e);
            return new SendResult(false, null, e.getMessage());
        }
    }

    @Override
    public SendResult sendSms(String toPhoneNumber, String body) {
        String syntheticMessageId = "local-dev-" + UUID.randomUUID();
        log.info("[local-dev-sms] Would send SMS to={} body=\"{}\" (no local SMS emulator; logged only) messageId={}",
                toPhoneNumber, body, syntheticMessageId);
        return new SendResult(true, syntheticMessageId, null);
    }
}
