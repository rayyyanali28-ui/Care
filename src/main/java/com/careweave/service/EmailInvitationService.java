package com.careweave.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class EmailInvitationService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:no-reply@careweave.local}")
    private String fromAddress;

    @Value("${careweave.app.base-url:http://localhost:8080}")
    private String baseUrl;

    public EmailInvitationService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean isEmailConfigured() {
        return mailSender != null && StringUtils.hasText(mailHost);
    }

    public boolean sendInvitationEmail(String recipientEmail,
                                       String familyName,
                                       String inviteCode,
                                       String inviteToken,
                                       String inviterName) {
        if (!isEmailConfigured()) {
            log.info("SMTP mail host is not configured. Share invite code {} manually with {}", inviteCode, recipientEmail);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (StringUtils.hasText(fromAddress)) {
                message.setFrom(fromAddress);
            }
            message.setTo(recipientEmail);
            message.setSubject("CareWeave Invitation — Join " + familyName);
            message.setText(
                    "Hello,\n\n" +
                    inviterName + " has invited you to join the \"" + familyName + "\" care coordination workspace on CareWeave.\n\n" +
                    "Family Invitation Code: " + inviteCode + "\n" +
                    "Join link: " + baseUrl + "/join-family?code=" + inviteCode + "&token=" + inviteToken + "\n\n" +
                    "CareWeave — Care is shared. Responsibility is clear."
            );
            mailSender.send(message);
            return true;
        } catch (Exception ex) {
            log.warn("Unable to send invitation email to {}: {}", recipientEmail, ex.getMessage());
            return false;
        }
    }
}
