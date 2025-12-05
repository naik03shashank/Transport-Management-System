package com.cargopro.tms.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bids", indexes = {
    @Index(name = "idx_bid_load_id", columnList = "loadId"),
    @Index(name = "idx_bid_transporter_id", columnList = "transporterId"),
    @Index(name = "idx_bid_status", columnList = "status"),
    @Index(name = "idx_bid_load_transporter", columnList = "loadId,transporterId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID bidId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loadId", nullable = false, foreignKey = @ForeignKey(name = "fk_bid_load"))
    private Load load;

    @Column(nullable = false, insertable = false, updatable = false)
    private UUID loadId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transporterId", nullable = false, foreignKey = @ForeignKey(name = "fk_bid_transporter"))
    private Transporter transporter;

    @Column(nullable = false, insertable = false, updatable = false)
    private UUID transporterId;

    @Column(nullable = false)
    private Double proposedRate;

    @Column(nullable = false)
    private Integer trucksOffered;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BidStatus status;

    @Column(nullable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() {
        if (load != null) {
            loadId = load.getLoadId();
        }
        if (transporter != null) {
            transporterId = transporter.getTransporterId();
        }
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }

    public enum BidStatus {
        PENDING, ACCEPTED, REJECTED
    }
}


