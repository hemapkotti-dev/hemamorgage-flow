package com.hemamorgage.ingestion.kafka;

import com.hemamorgage.ingestion.model.LoanModels.LoanApplicationSubmittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class LoanEventProducer {

    private static final Logger log = LoggerFactory.getLogger(LoanEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topicName;

    public LoanEventProducer(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topic-loan-submitted}") String topicName
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicName = topicName;
    }

    public void publishLoanSubmitted(LoanApplicationSubmittedEvent event) {
        kafkaTemplate.send(topicName, event.applicationId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish LoanApplicationSubmittedEvent for {}", event.applicationId(), ex);
                    } else if (result != null) {
                        log.info("Published loan {} to topic {} partition {} offset {}",
                                event.applicationId(),
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}