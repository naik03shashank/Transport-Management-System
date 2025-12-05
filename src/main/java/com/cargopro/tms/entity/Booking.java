package com.cargopro.tms.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bookings", indexes = {
    @Index(name = "idx_booking_load_id", columnList = "loadId"),
    @Index(name = "idx_booking_transporter_id", columnList = "transporterId"),
    @Index(name = "idx_booking_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID bookingId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loadId", nullable = false, foreignKey = @ForeignKey(name = "fk_booking_load"))
    private Load load;

    @Column(nullable = false, insertable = false, updatable = false)
    private UUID loadId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bidId", nullable = false, foreignKey = @ForeignKey(name = "fk_booking_bid"))
    private Bid bid;

    @Column(nullable = false, insertable = false, updatable = false)
    private UUID bidId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transporterId", nullable = false, foreignKey = @ForeignKey(name = "fk_booking_transporter"))
    private Transporter transporter;

    @Column(nullable = false, insertable = false, updatable = false)
    private UUID transporterId;

    @Column(nullable = false)
    private Integer allocatedTrucks;

    @Column(nullable = false)
    private Double finalRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(nullable = false)
    private LocalDateTime bookedAt;

    @PrePersist
    protected void onCreate() {
        if (load != null) {
            loadId = load.getLoadId();
        }
        if (bid != null) {
            bidId = bid.getBidId();
        }
        if (transporter != null) {
            transporterId = transporter.getTransporterId();
        }
        if (bookedAt == null) {
            bookedAt = LocalDateTime.now();
        }
    }

    public enum BookingStatus {
        CONFIRMED, COMPLETED, CANCELLED
    }
}


