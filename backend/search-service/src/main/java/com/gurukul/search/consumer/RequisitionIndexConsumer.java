package com.gurukul.search.consumer;

import com.gurukul.common.event.KafkaTopics;
import com.gurukul.common.event.RequisitionPublishedEvent;
import com.gurukul.search.document.JobDocument;
import com.gurukul.search.matching.embedding.EmbeddingClient;
import com.gurukul.search.repository.JobSearchRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.stream.Collectors;
import java.util.stream.Stream;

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
    private final EmbeddingClient embeddingClient;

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

        // Phase 1 MVP addition: populate the dense_vector field for a future kNN
        // "recommended jobs" search — additive only, doesn't restructure the
        // indexing logic above. Left null/omitted if embedding isn't available
        // (e.g. no OpenAI API key configured in this environment), same
        // graceful-degradation rule used everywhere else in the resume-matching
        // pipeline (see com.gurukul.search.matching). Not consumed by anything
        // yet — that's an intentionally deferred future feature.
        String embeddingText = Stream.of(event.title(), event.subject(), event.roleCategory())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" "));
        embeddingClient.embed(embeddingText).ifPresent(document::setEmbedding);

        jobSearchRepository.save(document);
        log.info("Indexed requisition {} into OpenSearch", event.requisitionId());
    }
}
