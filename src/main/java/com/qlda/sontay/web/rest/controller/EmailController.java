package com.qlda.sontay.web.rest.controller;

import com.qlda.sontay.dto.common.IResponseMessage;
import com.qlda.sontay.dto.common.SuccessResponseMessage;
import com.qlda.sontay.dto.mail.MailDto;
import com.qlda.sontay.service.mail.MailService;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.qlda.sontay.utils.ApiPaths.*;

@RestController
@RequestMapping(BASE_EMAIL)
@RequiredArgsConstructor
public class EmailController {
    private final MailService mailService;

    @PostMapping(SEND)
    public ResponseEntity<IResponseMessage> sendBulkMail(@RequestBody MailDto mailDto) throws MessagingException {
        mailService.sendBulkEmail(mailDto.getEmails(),mailDto.getSubject(),mailDto.getContent());
        return ResponseEntity.ok(SuccessResponseMessage.ProcessSuccessAndMessage("Gửi email thành công"));
    }
}
