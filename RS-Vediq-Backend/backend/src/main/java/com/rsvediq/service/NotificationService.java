package com.rsvediq.service;

import com.rsvediq.entity.Enquiry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends an e-mail to the company when a new enquiry arrives.
 * Works only when MAIL_HOST is set and a notification email is saved in
 * Admin -> Settings -> Notifications. Failures are logged, never shown to visitors.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final SettingService settings;
    private final String mailHost;
    private final String from;

    public NotificationService(ObjectProvider<JavaMailSender> mailSender, SettingService settings,
                               @Value("${spring.mail.host:}") String mailHost,
                               @Value("${spring.mail.username:}") String from) {
        this.mailSender = mailSender;
        this.settings = settings;
        this.mailHost = mailHost;
        this.from = from;
    }

    @Async
    public void newEnquiry(Enquiry e) {
        JavaMailSender sender = mailSender.getIfAvailable();
        String to = settings.value("notify.email", "");
        boolean enabled = "true".equals(settings.value("notify.enabled", "true"));
        if (sender == null || mailHost == null || mailHost.isBlank() || to.isBlank() || !enabled) {
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            if (!from.isBlank()) {
                msg.setFrom(from);
            }
            msg.setTo(to.split("[,;\\s]+"));
            if (e.getEmail() != null) {
                msg.setReplyTo(e.getEmail());
            }
            msg.setSubject("New enquiry: " + e.getName()
                    + (e.getInquiryType() != null ? " - " + e.getInquiryType() : ""));
            msg.setText("""
                    A new enquiry was sent from the website.

                    Name:      %s
                    Company:   %s
                    Email:     %s
                    Phone:     %s
                    Location:  %s
                    Type:      %s
                    Product:   %s
                    Quantity:  %s

                    Message:
                    %s

                    Open the admin panel -> Enquiries to reply and update its status.
                    """.formatted(v(e.getName()), v(e.getCompany()), v(e.getEmail()), v(e.getPhone()),
                    v(e.getLocation()), v(e.getInquiryType()), v(e.getProduct()), v(e.getQuantity()), v(e.getMessage())));
            sender.send(msg);
        } catch (RuntimeException ex) {
            log.warn("Enquiry email could not be sent: {}", ex.getMessage());
        }
    }

    /**
     * Optional automatic "we received your enquiry" email to the buyer
     * (Admin -> Website texts -> Notifications -> Auto-reply).
     */
    @Async
    public void acknowledge(Enquiry e) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || mailHost == null || mailHost.isBlank() || e.getEmail() == null
                || !"true".equals(settings.value("notify.autoreply", "false"))) {
            return;
        }
        try {
            String company = settings.value("company.name", "RS Vediq International");
            SimpleMailMessage msg = new SimpleMailMessage();
            if (!from.isBlank()) {
                msg.setFrom(from);
            }
            msg.setTo(e.getEmail());
            String replyTo = settings.value("contact.email", "");
            if (!replyTo.isBlank()) {
                msg.setReplyTo(replyTo);
            }
            msg.setSubject(settings.value("notify.autoreply_subject", "We received your enquiry – " + company));
            String body = settings.value("notify.autoreply_text", "")
                    .replace("{name}", e.getName())
                    .replace("{reference}", "ENQ-" + (1000 + e.getId()))
                    .replace("{company}", company);
            msg.setText(body);
            sender.send(msg);
        } catch (RuntimeException ex) {
            log.warn("Auto-reply email could not be sent: {}", ex.getMessage());
        }
    }

    /** Team alert: a buyer registered on the website and waits for approval. */
    @Async
    public void newBuyer(com.rsvediq.entity.Buyer b) {
        sendToTeam("New buyer registration: " + b.getName(), """
                A buyer registered on the website and is waiting for approval to see prices.

                Name:     %s
                Company:  %s
                Email:    %s
                Phone:    %s
                Location: %s

                Approve in Admin -> Buyers.
                """.formatted(v(b.getName()), v(b.getCompany()), v(b.getEmail()), v(b.getPhone()), v(b.getLocation())));
    }

    /** Buyer email: account approved, prices are now visible. */
    @Async
    public void buyerApproved(com.rsvediq.entity.Buyer b) {
        String company = settings.value("company.name", "RS Vediq International");
        send(b.getEmail(), "Your buyer account is approved – " + company, """
                Dear %s,

                Your buyer account with %s is approved. Log in on our website to see wholesale prices
                and minimum order quantities, and to follow your quotations and orders.

                Regards,
                %s
                """.formatted(v(b.getName()), company, company));
    }

    /** Team alert: a buyer accepted a quotation from the share link. */
    @Async
    public void quotationAccepted(com.rsvediq.entity.Quotation q) {
        sendToTeam("Quotation accepted: " + q.getNumber() + " – " + q.getBuyerName(),
                "The buyer accepted quotation " + q.getNumber() + " (" + q.getCurrency() + " " + q.getTotal() + ").\n\n"
                        + "Open Admin -> Quotations to convert it into an order.");
    }

    private void sendToTeam(String subject, String text) {
        if (!"true".equals(settings.value("notify.enabled", "true"))) {
            return;
        }
        String to = settings.value("notify.email", "");
        if (!to.isBlank()) {
            send(to, subject, text);
        }
    }

    private void send(String to, String subject, String text) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || mailHost == null || mailHost.isBlank() || to == null || to.isBlank()) {
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            if (!from.isBlank()) {
                msg.setFrom(from);
            }
            msg.setTo(to.split("[,;\\s]+"));
            msg.setSubject(subject);
            msg.setText(text);
            sender.send(msg);
        } catch (RuntimeException ex) {
            log.warn("Email could not be sent: {}", ex.getMessage());
        }
    }

    private static String v(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
