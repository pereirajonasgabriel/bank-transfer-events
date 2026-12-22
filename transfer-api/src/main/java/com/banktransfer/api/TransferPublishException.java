package com.banktransfer.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class TransferPublishException extends RuntimeException {

    public TransferPublishException(Throwable cause) {
        super("Could not publish the transfer event", cause);
    }
}
