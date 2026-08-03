package com.gurukul.api.search.consumer;

import com.gurukul.api.config.KafkaTopics;
import com.gurukul.api.hiring.event.RequisitionPublishedEvent;
import com.gurukul.api.search.document.JobDocument;
import com.gurukul.api.search.repository.JobSearchRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * The "search-indexer" from the Architecture doc (Prompt 4): reacts to
 * {@code hiring.requisition-published} and upserts OpenSearch/Elasticsearch,
 * so nothing else in the platform has to dual-write to keep search in sync.
 */
@Component
@RequiredArgsConstructor
public class RequisitionIndexConsumer {

    private static final Logger log = LoggerFactory.getLogger(RequisitionIndexConsumer.class);

    private final JobSearchRepository jobSearchRepository;

    @KafkaListener(topics = KafkaTopics.REQUISITION_PUBLISHED, groupId = "search-indexer")
    public void onRequisitionPublished(RequisitionPublishedEvent event) {
        JobDocument document = new JobDocument(
                event.requisitionId().toString(),
                event.title(),
                event.subject(),
                event.engagementType(),
                event.roleCategory(),
                event.institutionId().toString(),
                event.institutionName(),
                event.city(),
                event.state(),
                event.publishedAt());
        jobSearchRepository.save(document);
        log.info("Indexed requisition {} into OpenSearch", event.requisitionId());
    }
}
