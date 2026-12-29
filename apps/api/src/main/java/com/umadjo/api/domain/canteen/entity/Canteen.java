package com.umadjo.api.domain.canteen.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "canteens")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Canteen {

    public static final int NAME_MAX_LENGTH = 80;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = NAME_MAX_LENGTH)
    private String name;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, updatable = false)
    private long receivedCents;

    @Column(name = "transaction_id")
    private UUID transactionId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
