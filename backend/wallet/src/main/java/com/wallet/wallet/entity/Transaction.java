package com.wallet.wallet.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TxType type;

    private String description;

    // set only on REVERSAL transactions: the id of the transaction being undone.
    // UNIQUE means a transaction can be reversed at most once (enforced by the database).
    @Column(unique = true)
    private Long reversalOf;

    private Instant createdAt = Instant.now();

    public Long getId() { return id; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public TxType getType() { return type; }
    public void setType(TxType type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getReversalOf() { return reversalOf; }
    public void setReversalOf(Long reversalOf) { this.reversalOf = reversalOf; }

    public Instant createdAt() { return createdAt; }
    public Instant getCreatedAt() { return createdAt; }
}