package com.umadjo.api.domain.canteen.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "debtors")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Debtor {

    public static final int NAME_MAX_LENGTH = 80;

    @Id
    private UUID id;

    @Column(nullable = false, length = NAME_MAX_LENGTH)
    private String name;

    @Column(nullable = false, length = NAME_MAX_LENGTH)
    private String nameKey;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
