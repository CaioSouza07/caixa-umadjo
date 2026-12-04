package com.umadjo.api.domain.settings.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cash_settings")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class CashSettings {

    public static final short SINGLETON_ID = 1;

    @Id
    private Short id;

    @Column(nullable = false)
    private long openingBalanceCents;

    @Column(nullable = false)
    private Instant updatedAt;
}
