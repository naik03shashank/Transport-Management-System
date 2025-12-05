package com.cargopro.tms.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "transporters", indexes = {
    @Index(name = "idx_transporter_id", columnList = "transporterId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Transporter {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID transporterId;

    @Column(nullable = false, unique = true)
    private String companyName;

    @Column(nullable = false)
    private Double rating = 0.0;

    @ElementCollection
    @CollectionTable(name = "transporter_trucks", joinColumns = @JoinColumn(name = "transporter_id"))
    @MapKeyColumn(name = "truck_type")
    @Column(name = "count")
    private Map<String, Integer> availableTrucks = new HashMap<>();

    @OneToMany(mappedBy = "transporter", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Bid> bids = new ArrayList<>();

    @OneToMany(mappedBy = "transporter", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Booking> bookings = new ArrayList<>();

    public Integer getAvailableTrucksForType(String truckType) {
        return availableTrucks.getOrDefault(truckType, 0);
    }

    public void deductTrucks(String truckType, int count) {
        int current = getAvailableTrucksForType(truckType);
        if (current < count) {
            throw new IllegalStateException("Insufficient trucks available");
        }
        availableTrucks.put(truckType, current - count);
    }

    public void addTrucks(String truckType, int count) {
        int current = getAvailableTrucksForType(truckType);
        availableTrucks.put(truckType, current + count);
    }
}

