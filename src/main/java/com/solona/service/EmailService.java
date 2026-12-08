package com.solona.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender javaMailSender;

    @Value("${spring.mail.username:noreply@solona.local}")
    private String fromEmail;

    public void sendVerificationOtpEmail(String userEmail, String otp, String subject, String text)
            throws MessagingException {
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper mimeMessageHelper = new MimeMessageHelper(mimeMessage, "utf-8");

            if (fromEmail != null && !fromEmail.isBlank()) {
                mimeMessageHelper.setFrom(fromEmail);
            }
            mimeMessageHelper.setTo(userEmail);
            mimeMessageHelper.setSubject(subject);
            mimeMessageHelper.setText(text, false);

            javaMailSender.send(mimeMessage);
        } catch (MailException e) {
            log.error("Failed to send verification email to {}", userEmail, e);
            throw new MailSendException("Failed to send email: " + e.getMessage(), e);
        }
    }
}