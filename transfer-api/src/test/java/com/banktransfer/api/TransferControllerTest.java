package com.banktransfer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Loads only the web layer and the real TransferPublisher. KafkaTemplate is a mock, so Kafka is not needed
@WebMvcTest(TransferController.class)
@Import(TransferPublisher.class)
class TransferControllerTest {

    private static final String VALID_BODY = """
            { "fromAccount": "123", "toAccount": "456", "amount": 250.00 }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KafkaTemplate<String, TransferEvent> kafkaTemplate;

    @Test
    void validRequestPublishesEventAndReturns202() throws Exception {
        // A completed future means the broker confirmed the event
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        ResultActions response = postTransfer(VALID_BODY).andExpect(status().isAccepted());

        ArgumentCaptor<TransferEvent> captor = ArgumentCaptor.forClass(TransferEvent.class);
        // The key is the source account
        verify(kafkaTemplate).send(eq("transfers.requested"), eq("123"), captor.capture());
        TransferEvent event = captor.getValue();
        assertThat(event.fromAccount()).isEqualTo("123");
        assertThat(event.toAccount()).isEqualTo("456");
        assertThat(event.amount()).isEqualByComparingTo("250.00");
        response.andExpect(jsonPath("$.id").value(event.id().toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
            { "fromAccount": "", "toAccount": "456", "amount": 250.00 }""",
            """
            { "fromAccount": "123", "toAccount": " ", "amount": 250.00 }""",
            """
            { "fromAccount": "123", "toAccount": "456", "amount": 0 }""",
            """
            { "fromAccount": "123", "toAccount": "456" }"""
    })
    void invalidRequestReturns400AndPublishesNothing(String body) throws Exception {
        postTransfer(body).andExpect(status().isBadRequest());

        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void returns503WhenBrokerDoesNotConfirm() throws Exception {
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("no confirmation")));

        postTransfer(VALID_BODY).andExpect(status().isServiceUnavailable());
    }

    @Test
    void returns503WhenSendFails() throws Exception {
        when(kafkaTemplate.send(any(), any(), any())).thenThrow(new KafkaException("send failed"));

        postTransfer(VALID_BODY).andExpect(status().isServiceUnavailable());
    }

    private ResultActions postTransfer(String body) throws Exception {
        return mockMvc.perform(post("/transfers").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
