package com.cargopro.tms.repository;

import com.cargopro.tms.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    List<Booking> findByLoadId(UUID loadId);

    List<Booking> findByTransporterId(UUID transporterId);

    @Query("SELECT b FROM Booking b WHERE b.loadId = :loadId AND b.status != 'CANCELLED'")
    List<Booking> findActiveBookingsByLoadId(@Param("loadId") UUID loadId);

    @Query("SELECT COALESCE(SUM(b.allocatedTrucks), 0) FROM Booking b WHERE b.loadId = :loadId AND b.status != 'CANCELLED'")
    Integer getTotalAllocatedTrucksForLoad(@Param("loadId") UUID loadId);
}


