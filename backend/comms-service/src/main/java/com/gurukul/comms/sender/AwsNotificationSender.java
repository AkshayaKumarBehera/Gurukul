package com.gurukul.comms.sender;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.Body;
import software.amazon.awssdk.services.sesv2.model.Content;
import software.amazon.awssdk.services.sesv2.model.Destination;
import software.amazon.awssdk.services.sesv2.model.EmailContent;
import software.amazon.awssdk.services.sesv2.model.Message;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;
import software.amazon.awssdk.services.sesv2.model.SesV2Exception;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import software.amazon.awssdk.services.sns.model.SnsException;

/**
 * Real-cloud sending path: AWS SES v2 for email, SNS for SMS (a direct
 * {@code PublishRequest} to a phone number, no SNS topic involved). Opt-in
 * via {@code gurukul.notifications.provider=aws} — inactive by default,
 * since this sandbox has no real AWS credentials to exercise it with. Built
 * structurally complete and verified to compile, matching the same
 * "build the real thing, don't fake it, but don't expect to exercise it live"
 * posture already established elsewhere in this project for AWS/OpenAI/
 * Razorpay integrations.
 *
 * <p>{@link SesV2Client} / {@link SnsClient} resolve credentials from the
 * default AWS credential provider chain (env vars, {@code ~/.aws/credentials},
 * instance profile, etc.) and region from the default region provider chain —
 * nothing is hardcoded here.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "gurukul.notifications", name = "provider", havingValue = "aws")
public class AwsNotificationSender implements NotificationSender {

    @Value("${gurukul.notifications.aws.from-address:no-reply@gurukul.example.com}")
    private String fromAddress;

    private final SesV2Client sesV2Client = SesV2Client.builder().build();
    private final SnsClient snsClient = SnsClient.builder().build();

    @Override
    public SendResult sendEmail(String toAddress, String subject, String body) {
        try {
            SendEmailRequest request = SendEmailRequest.builder()
                    .fromEmailAddress(fromAddress)
                    .destination(Destination.builder().toAddresses(toAddress).build())
                    .content(EmailContent.builder()
                            .simple(Message.builder()
                                    .subject(Content.builder().data(subject).build())
                                    .body(Body.builder()
                                            .text(Content.builder().data(body).build())
                                            .build())
                                    .build())
                            .build())
                    .build();
            SendEmailResponse response = sesV2Client.sendEmail(request);
            return new SendResult(true, response.messageId(), null);
        } catch (SesV2Exception e) {
            log.error("SES sendEmail failed for {}", toAddress, e);
            return new SendResult(false, null, e.getMessage());
        }
    }

    @Override
    public SendResult sendSms(String toPhoneNumber, String body) {
        try {
            PublishRequest request = PublishRequest.builder()
                    .phoneNumber(toPhoneNumber)
                    .message(body)
                    .build();
            PublishResponse response = snsClient.publish(request);
            return new SendResult(true, response.messageId(), null);
        } catch (SnsException e) {
            log.error("SNS publish failed for {}", toPhoneNumber, e);
            return new SendResult(false, null, e.getMessage());
        }
    }
}
