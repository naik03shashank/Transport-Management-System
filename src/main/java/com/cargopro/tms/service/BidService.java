package com.cargopro.tms.service;

import com.cargopro.tms.dto.BidDTO;
import com.cargopro.tms.dto.CreateBidRequest;
import com.cargopro.tms.entity.Bid;
import com.cargopro.tms.entity.Load;
import com.cargopro.tms.entity.Transporter;
import com.cargopro.tms.exception.InsufficientCapacityException;
import com.cargopro.tms.exception.InvalidStatusTransitionException;
import com.cargopro.tms.exception.ResourceNotFoundException;
import com.cargopro.tms.repository.BidRepository;
import com.cargopro.tms.repository.LoadRepository;
import com.cargopro.tms.repository.TransporterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BidService {

    private final BidRepository bidRepository;
    private final LoadRepository loadRepository;
    private final TransporterRepository transporterRepository;
    private final LoadService loadService;

    @Transactional
    public BidDTO createBid(CreateBidRequest request) {
        Load load = loadRepository.findById(request.getLoadId())
                .orElseThrow(() -> new ResourceNotFoundException("Load not found with id: " + request.getLoadId()));

        if (load.getStatus() == Load.LoadStatus.CANCELLED || load.getStatus() == Load.LoadStatus.BOOKED) {
            throw new InvalidStatusTransitionException("Cannot bid on a load with status: " + load.getStatus());
        }

        Transporter transporter = transporterRepository.findById(request.getTransporterId())
                .orElseThrow(() -> new ResourceNotFoundException("Transporter not found with id: " + request.getTransporterId()));

        // Rule 1: Capacity Validation
        Integer availableTrucks = transporter.getAvailableTrucksForType(load.getTruckType());
        if (availableTrucks < request.getTrucksOffered()) {
            throw new InsufficientCapacityException(
                    String.format("Insufficient capacity. Available: %d, Requested: %d", availableTrucks, request.getTrucksOffered())
            );
        }

        Bid bid = new Bid();
        bid.setLoad(load);
        bid.setTransporter(transporter);
        bid.setProposedRate(request.getProposedRate());
        bid.setTrucksOffered(request.getTrucksOffered());
        bid.setStatus(Bid.BidStatus.PENDING);

        Bid saved = bidRepository.save(bid);

        // Rule 2: Update load status to OPEN_FOR_BIDS when first bid received
        if (load.getStatus() == Load.LoadStatus.POSTED) {
            loadService.updateLoadStatusToOpenForBids(load.getLoadId());
        }

        return convertToDTO(saved);
    }

    public Page<BidDTO> getBids(UUID loadId, UUID transporterId, Bid.BidStatus status, Pageable pageable) {
        Page<Bid> bids;
        if (loadId != null && transporterId != null && status != null) {
            bids = bidRepository.findByLoadIdAndTransporterIdAndStatus(loadId, transporterId, status, pageable);
        } else if (loadId != null && transporterId != null) {
            bids = bidRepository.findByLoadIdAndTransporterId(loadId, transporterId, pageable);
        } else if (loadId != null && status != null) {
            bids = bidRepository.findByLoadIdAndStatus(loadId, status, pageable);
        } else if (loadId != null) {
            bids = bidRepository.findByLoadId(loadId, pageable);
        } else if (transporterId != null && status != null) {
            bids = bidRepository.findByTransporterIdAndStatus(transporterId, status, pageable);
        } else if (transporterId != null) {
            bids = bidRepository.findByTransporterId(transporterId, pageable);
        } else if (status != null) {
            bids = bidRepository.findByStatus(status, pageable);
        } else {
            bids = bidRepository.findAll(pageable);
        }
        return bids.map(this::convertToDTO);
    }

    public BidDTO getBidById(UUID bidId) {
        Bid bid = bidRepository.findById(bidId)
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found with id: " + bidId));
        return convertToDTO(bid);
    }

    @Transactional
    public BidDTO rejectBid(UUID bidId) {
        Bid bid = bidRepository.findById(bidId)
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found with id: " + bidId));

        if (bid.getStatus() != Bid.BidStatus.PENDING) {
            throw new InvalidStatusTransitionException("Can only reject PENDING bids");
        }

        bid.setStatus(Bid.BidStatus.REJECTED);
        Bid saved = bidRepository.save(bid);
        return convertToDTO(saved);
    }

    private BidDTO convertToDTO(Bid bid) {
        BidDTO dto = new BidDTO();
        dto.setBidId(bid.getBidId());
        dto.setLoadId(bid.getLoadId());
        dto.setTransporterId(bid.getTransporterId());
        dto.setProposedRate(bid.getProposedRate());
        dto.setTrucksOffered(bid.getTrucksOffered());
        dto.setStatus(bid.getStatus());
        dto.setSubmittedAt(bid.getSubmittedAt());

        // Fetch transporter details
        Transporter transporter = transporterRepository.findById(bid.getTransporterId()).orElse(null);
        if (transporter != null) {
            dto.setTransporterCompanyName(transporter.getCompanyName());
            dto.setTransporterRating(transporter.getRating());
        }

        return dto;
    }
}

