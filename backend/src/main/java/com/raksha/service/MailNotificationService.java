package com.raksha.service;

import com.raksha.entity.SosAlert;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(MailNotificationService.class);

    @Value("${raksha.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    private final JavaMailSender mailSender;

    public MailNotificationService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean sendSosEmails(SosAlert alert, List<String> recipients, String senderName) {
        if (recipients == null || recipients.isEmpty()) return false;
        if (!mailEnabled || mailSender == null || fromEmail == null || fromEmail.isBlank()) {
            log.info("[SOS-EMAIL-SIMULATED] Alert {} ({}) for {} -> recipients: {}",
                    alert.getAlertCode(), alert.getSeverity(), senderName, recipients);
            return false;
        }
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");
            helper.setFrom(fromEmail, "Raksha Safety System");
            helper.setTo(recipients.toArray(new String[0]));
            helper.setSubject("RAKSHA EMERGENCY ALERT [" + alert.getAlertCode() + "] - " + alert.getSeverity());
            String mapUrl = (alert.getLatitude() != null && alert.getLongitude() != null)
                    ? "https://www.google.com/maps/search/?api=1&query=" + alert.getLatitude() + "," + alert.getLongitude()
                    : "https://www.google.com/maps";
            helper.setText(
                "<div style='padding:24px;border:3px solid #ef4444;border-radius:12px;font-family:sans-serif;'>" +
                "<h2 style='color:#ef4444;margin:0 0 12px'>RAKSHA EMERGENCY ALERT</h2>" +
                "<p><b>Sender:</b> " + senderName + "</p>" +
                "<p><b>Code:</b> " + alert.getAlertCode() + " | <b>Severity:</b> " + alert.getSeverity() + "</p>" +
                "<p><b>Message:</b> " + (alert.getMessage() == null ? "Immediate assistance needed!" : alert.getMessage()) + "</p>" +
                "<p><a href='" + mapUrl + "' style='display:inline-block;background:#ef4444;color:#fff;padding:12px 20px;border-radius:8px;text-decoration:none;font-weight:bold;'>TRACK LIVE LOCATION</a></p>" +
                "</div>", true);
            mailSender.send(msg);
            return true;
        } catch (Exception ex) {
            log.warn("Failed to dispatch SOS email: {}", ex.getMessage());
            return false;
        }
    }
}
