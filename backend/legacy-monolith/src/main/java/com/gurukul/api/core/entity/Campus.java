package com.gurukul.api.core.entity;

import com.gurukul.api.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** Mirrors {@code core.campuses} from the Database Design (Prompt 3). */
@Getter
@Setter
@Entity
@Table(name = "campuses", schema = "core")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Campus extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @Column(nullable = false)
    private String name;

    private String city;

    private String state;

    @Column(nullable = false)
    @lombok.Builder.Default
    private String country = "IN";

    @Column(nullable = false)
    @lombok.Builder.Default
    private String timezone = "Asia/Kolkata";
}
