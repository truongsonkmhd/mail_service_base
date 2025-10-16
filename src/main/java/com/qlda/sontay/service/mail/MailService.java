package com.qlda.sontay.service.mail;

import jakarta.mail.MessagingException;

import java.util.List;

public interface MailService {
    void sendBulkEmail(List<String> emails, String subject, String content) throws MessagingException;
}
