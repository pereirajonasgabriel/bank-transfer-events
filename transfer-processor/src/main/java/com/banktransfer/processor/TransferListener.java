package com.banktransfer.processor;

import java.util.Optional;
import java.util.concurrent.ExecutionException;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class TransferListener {

    static final String REQUESTED_TOPIC = "transfers.requested";
    static final String PROCESSED_TOPIC = "transfers.processed";

    private static final Logger log = LoggerFactory.getLogger(TransferListener.class);

    private final TransferProcessor processor;
    private final KafkaTemplate<String, TransferResult> kafkaTemplate;

    public TransferListener(TransferProcessor processor, KafkaTemplate<String, TransferResult> kafkaTemplate) {
        this.processor = processor;
        this.kafkaTemplate = kafkaTemplate;
    }

    // Any exception thrown here makes the error handler retry the event
    @KafkaListener(topics = REQUESTED_TOPIC)
    public void onTransferRequested(ConsumerRecord<String, TransferEvent> record)
            throws ExecutionException, InterruptedException {
        TransferEvent event = record.value();
        log.info("Received event: id={} key={} partition={} offset={}",
                event.id(), record.key(), record.partition(), record.offset());

        Optional<TransferResult> result = processor.process(event);
        if (result.isEmpty()) {
            log.info("Ignored duplicate event: id={} key={} partition={} offset={}",
                    event.id(), record.key(), record.partition(), record.offset());
            return;
        }

        // Same key as the request, so results from the same account keep their order.
        // get() waits for the broker to confirm: only then is the event marked as processed
        kafkaTemplate.send(PROCESSED_TOPIC, record.key(), result.get()).get();
        processor.markAsProcessed(event.id());
        log.info("Published result: id={} key={} partition={} offset={} status={} reason={}",
                event.id(), record.key(), record.partition(), record.offset(),
                result.get().status(), result.get().reason());
    }
}
