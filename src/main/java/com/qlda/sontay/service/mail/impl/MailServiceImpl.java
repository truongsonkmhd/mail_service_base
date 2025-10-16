package com.qlda.sontay.service.mail.impl;

import com.qlda.sontay.domain.MailBatch;
import com.qlda.sontay.repository.MailBatchRepository;
import com.qlda.sontay.service.mail.MailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class MailServiceImpl implements MailService {
    JavaMailSender mailSender;
    MailBatchRepository mailBatchRepository;
    MongoTemplate mongoTemplate;

    @Value("${spring.mail.username}")
    @NonFinal
    private String mailUsername;

//    @Retryable(
//        retryFor = { MessagingException.class, MailException.class},
//        maxAttempts = 5,
//        backoff = @Backoff(delay = 2000)
//    )
    private void sendEmail(String to, String subject, String content) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(content, true);
        helper.setFrom(mailUsername);
        mailSender.send(message);
    }

    @Async
    @Override
    public void sendBulkEmail(List<String> emails, String subject, String content) throws MessagingException {
        if(!emails.isEmpty()){
            if (emails.size() <= 5) {
                MailBatch lessMail = MailBatch.builder()
                    .recipients(emails)
                    .subject(subject)
                    .content(content)
                    .build();
                this.sendBatch(lessMail);
            } else {
                emails.forEach(email -> {
                    try {
                        sendEmail(email, subject, content);
                    } catch (Exception e) {
                        log.error("Lỗi khi gửi mail: {}", e.getMessage(), e);
                    }
                });
            }
        }
    }

    @Scheduled(fixedDelay = 300000) // mỗi 5 phút
    public void processPendingBatches() {
        List<MailBatch> batches = mailBatchRepository.findBySentFalseOrderByCreatedAtAsc();

        for (MailBatch batch : batches) {
            if(batches.size() <= 5){
                try {
                    sendBatch(batch);
                    batch.setSent(true);
                    batch.setSentAt(new Date());
                    mailBatchRepository.save(batch);
                } catch (Exception e) {
                    batch.setRetryCount(batch.getRetryCount() + 1);
                    mailBatchRepository.save(batch);

                    if (batch.getRetryCount() >= 5) {
                        // gửi thất bại nhiều lần thì có thể xoá hoặc đánh dấu "failed"
                        mailBatchRepository.delete(batch);
                    }
                }
            } else {
                batch.getRecipients().forEach(email -> {
                    try {
                        sendEmail(email, batch.getSubject(), batch.getContent());
                        batch.setSent(true);
                        batch.setSentAt(new Date());
                        mailBatchRepository.save(batch);
                    } catch (Exception e) {
                        batch.setRetryCount(batch.getRetryCount() + 1);
                        mailBatchRepository.save(batch);

                        if (batch.getRetryCount() >= 5) {
                            // gửi thất bại nhiều lần thì có thể xoá hoặc đánh dấu "failed"
                            mailBatchRepository.delete(batch);
                        }
                    }
                });
            }
        }
    }

    private void sendBatch(MailBatch batch) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(batch.getRecipients().toArray(new String[0]));
        helper.setSubject(batch.getSubject());
        helper.setText(batch.getContent(), true);
        mailSender.send(message);
    }

    @Scheduled(cron = "0 0 3 * * *") // 3h sáng hàng ngày
    public void cleanupOldSentBatches() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -7);
        Date cutoff = cal.getTime();

        Query query = new Query(Criteria.where("sent").is(true).and("sentAt").lt(cutoff));
        long deleted = mongoTemplate.remove(query, MailBatch.class).getDeletedCount();
        log.info("Đã xoá {} mail batch gửi trước ngày {}", deleted, cutoff);
    }
}
