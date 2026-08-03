package com.gurukul.api.search.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.Instant;

/**
 * Denormalized from {@code hiring.requisitions}, kept in sync by
 * {@link com.gurukul.api.search.consumer.RequisitionIndexConsumer} reacting
 * to the {@code hiring.requisition-published} Kafka topic — the same
 * event-driven indexing pattern the Architecture doc (Prompt 4) specifies,
 * rather than a separate CDC pipeline.
 */
@Document(indexName = "jobs")
public class JobDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text)
    private String title;

    @Field(type = FieldType.Text)
    private String subject;

    @Field(type = FieldType.Keyword)
    private String engagementType;

    @Field(type = FieldType.Keyword)
    private String roleCategory;

    @Field(type = FieldType.Keyword)
    private String institutionId;

    @Field(type = FieldType.Text)
    private String institutionName;

    @Field(type = FieldType.Keyword)
    private String city;

    @Field(type = FieldType.Keyword)
    private String state;

    @Field(type = FieldType.Date)
    private Instant publishedAt;

    public JobDocument() {
    }

    public JobDocument(String id, String title, String subject, String engagementType, String roleCategory,
                        String institutionId, String institutionName, String city, String state, Instant publishedAt) {
        this.id = id;
        this.title = title;
        this.subject = subject;
        this.engagementType = engagementType;
        this.roleCategory = roleCategory;
        this.institutionId = institutionId;
        this.institutionName = institutionName;
        this.city = city;
        this.state = state;
        this.publishedAt = publishedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getEngagementType() { return engagementType; }
    public void setEngagementType(String engagementType) { this.engagementType = engagementType; }
    public String getRoleCategory() { return roleCategory; }
    public void setRoleCategory(String roleCategory) { this.roleCategory = roleCategory; }
    public String getInstitutionId() { return institutionId; }
    public void setInstitutionId(String institutionId) { this.institutionId = institutionId; }
    public String getInstitutionName() { return institutionName; }
    public void setInstitutionName(String institutionName) { this.institutionName = institutionName; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
