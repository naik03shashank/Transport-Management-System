package com.cargopro.tms.repository;

import com.cargopro.tms.entity.Bid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BidRepository extends JpaRepository<Bid, UUID> {

    Page<Bid> findByLoadId(UUID loadId, Pageable pageable);

    Page<Bid> findByTransporterId(UUID transporterId, Pageable pageable);

    Page<Bid> findByLoadIdAndTransporterId(UUID loadId, UUID transporterId, Pageable pageable);

    Page<Bid> findByStatus(Bid.BidStatus status, Pageable pageable);

    Page<Bid> findByLoadIdAndStatus(UUID loadId, Bid.BidStatus status, Pageable pageable);

    Page<Bid> findByTransporterIdAndStatus(UUID transporterId, Bid.BidStatus status, Pageable pageable);

    Page<Bid> findByLoadIdAndTransporterIdAndStatus(UUID loadId, UUID transporterId, Bid.BidStatus status, Pageable pageable);

    @Query("SELECT b FROM Bid b WHERE b.loadId = :loadId AND b.status = 'PENDING'")
    List<Bid> findPendingBidsByLoadId(@Param("loadId") UUID loadId);

    @Query("SELECT b FROM Bid b WHERE b.loadId = :loadId AND b.status = 'ACCEPTED'")
    Optional<Bid> findAcceptedBidByLoadId(@Param("loadId") UUID loadId);

    boolean existsByLoadIdAndTransporterIdAndStatus(UUID loadId, UUID transporterId, Bid.BidStatus status);
}


