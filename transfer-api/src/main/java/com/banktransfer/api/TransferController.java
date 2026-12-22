package com.banktransfer.api;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController {

    // 202 Accepted: the request was received, but it will be processed later
    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void create(@Valid @RequestBody TransferRequest request) {
        // Publishing the event to Kafka comes in issue #4
    }
}
