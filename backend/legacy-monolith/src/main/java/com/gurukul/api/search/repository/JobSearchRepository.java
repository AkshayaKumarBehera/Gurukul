package com.gurukul.api.search.repository;

import com.gurukul.api.search.document.JobDocument;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.data.elasticsearch.annotations.Query;

public interface JobSearchRepository extends ElasticsearchRepository<JobDocument, String> {

    @Query("""
        {
          "multi_match": {
            "query": "?0",
            "fields": ["title^3", "subject^2", "institutionName"],
            "fuzziness": "AUTO"
          }
        }
        """)
    org.springframework.data.domain.Page<JobDocument> searchByKeyword(String keyword, Pageable pageable);
}
