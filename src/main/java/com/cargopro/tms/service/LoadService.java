package com.cargopro.tms.service;

import com.cargopro.tms.dto.BidDTO;
import com.cargopro.tms.dto.CreateLoadRequest;
import com.cargopro.tms.dto.LoadDTO;
import com.cargopro.tms.entity.Bid;
import com.cargopro.tms.entity.Load;
import com.cargopro.tms.entity.Transporter;
import com.cargopro.tms.exception.InvalidStatusTransitionException;
import com.cargopro.tms.exception.ResourceNotFoundException;
import com.cargopro.tms.repository.BidRepository;
import com.cargopro.tms.repository.BookingRepository;
import com.cargopro.tms.repository.LoadRepository;
import com.cargopro.tms.repository.TransporterRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LoadService {

    private final LoadRepository loadRepository;
    private final BidRepository bidRepository;
    private final BookingRepository bookingRepository;
    private final TransporterRepository transporterRepository;

    @Transactional
    public LoadDTO createLoad(CreateLoadRequest request) {
        Load load = new Load();
        load.setShipperId(request.getShipperId());
        load.setLoadingCity(request.getLoadingCity());
        load.setUnloadingCity(request.getUnloadingCity());
        load.setLoadingDate(request.getLoadingDate());
        load.setProductType(request.getProductType());
        load.setWeight(request.getWeight());
        load.setWeightUnit(request.getWeightUnit());
        load.setTruckType(request.getTruckType());
        load.setNoOfTrucks(request.getNoOfTrucks());
        load.setStatus(Load.LoadStatus.POSTED);
        load.setDatePosted(LocalDateTime.now());
        load.setVersion(0L);

        Load saved = loadRepository.save(load);
        return convertToDTO(saved);
    }

    public Page<LoadDTO> getLoads(String shipperId, Load.LoadStatus status, Pageable pageable) {
        Page<Load> loads;
        if (shipperId != null && status != null) {
            loads = loadRepository.findByShipperIdAndStatus(shipperId, status, pageable);
        } else if (shipperId != null) {
            loads = loadRepository.findByShipperId(shipperId, pageable);
        } else if (status != null) {
            loads = loadRepository.findByStatus(status, pageable);
        } else {
            loads = loadRepository.findAll(pageable);
        }
        return loads.map(this::convertToDTO);
    }

    public LoadDTO getLoadById(java.util.UUID loadId) {
        Load load = loadRepository.findByIdWithBids(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load not found with id: " + loadId));
        return convertToDTO(load);
    }

    @Transactional
    public LoadDTO cancelLoad(java.util.UUID loadId) {
        Load load = loadRepository.findById(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load not found with id: " + loadId));

        if (load.getStatus() == Load.LoadStatus.BOOKED) {
            throw new InvalidStatusTransitionException("Cannot cancel a load that is already BOOKED");
        }

        if (load.getStatus() == Load.LoadStatus.CANCELLED) {
            throw new InvalidStatusTransitionException("Load is already CANCELLED");
        }

        load.setStatus(Load.LoadStatus.CANCELLED);
        Load saved = loadRepository.save(load);
        return convertToDTO(saved);
    }

    public List<BidDTO> getBestBids(java.util.UUID loadId) {
        Load load = loadRepository.findById(loadId)
                .orElseThrow(() -> new ResourceNotFoundException("Load not found with id: " + loadId));

        List<Bid> pendingBids = bidRepository.findPendingBidsByLoadId(loadId);

        return pendingBids.stream()
                .map(bid -> {
                    Transporter transporter = transporterRepository.findById(bid.getTransporterId())
                            .orElseThrow(() -> new ResourceNotFoundException("Transporter not found"));
                    
                    BidDTO dto = convertBidToDTO(bid);
                    dto.setTransporterRating(transporter.getRating());
                    
                    // Calculate score: (1 / proposedRate) * 0.7 + (rating / 5) * 0.3
                    double rateScore = (1.0 / bid.getProposedRate()) * 0.7;
                    double ratingScore = (transporter.getRating() / 5.0) * 0.3;
                    dto.setScore(rateScore + ratingScore);
                    
                    return dto;
                })
                .sorted(Comparator.comparing(BidDTO::getScore).reversed())
                .collect(Collectors.toList());
    }

    @Transactional
    public void updateLoadStatusToOpenForBids(java.util.UUID loadId) {
        try {
            Load load = loadRepository.findById(loadId)
                    .orElseThrow(() -> new ResourceNotFoundException("Load not found with id: " + loadId));

            if (load.getStatus() == Load.LoadStatus.POSTED) {
                load.setStatus(Load.LoadStatus.OPEN_FOR_BIDS);
                loadRepository.save(load);
            }
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new com.cargopro.tms.exception.LoadAlreadyBookedException("Load was modified concurrently");
        }
    }

    @Transactional
    public void updateLoadStatusToBooked(java.util.UUID loadId) {
        try {
            Load load = loadRepository.findById(loadId)
                    .orElseThrow(() -> new ResourceNotFoundException("Load not found with id: " + loadId));

            Integer totalAllocated = bookingRepository.getTotalAllocatedTrucksForLoad(loadId);
            if (totalAllocated != null && totalAllocated >= load.getNoOfTrucks()) {
                load.setStatus(Load.LoadStatus.BOOKED);
                loadRepository.save(load);
            }
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new com.cargopro.tms.exception.LoadAlreadyBookedException("Load was modified concurrently");
        }
    }

    private LoadDTO convertToDTO(Load load) {
        LoadDTO dto = new LoadDTO();
        dto.setLoadId(load.getLoadId());
        dto.setShipperId(load.getShipperId());
        dto.setLoadingCity(load.getLoadingCity());
        dto.setUnloadingCity(load.getUnloadingCity());
        dto.setLoadingDate(load.getLoadingDate());
        dto.setProductType(load.getProductType());
        dto.setWeight(load.getWeight());
        dto.setWeightUnit(load.getWeightUnit());
        dto.setTruckType(load.getTruckType());
        dto.setNoOfTrucks(load.getNoOfTrucks());
        dto.setStatus(load.getStatus());
        dto.setDatePosted(load.getDatePosted());

        // Calculate remaining trucks
        Integer totalAllocated = bookingRepository.getTotalAllocatedTrucksForLoad(load.getLoadId());
        dto.setRemainingTrucks(load.getNoOfTrucks() - (totalAllocated != null ? totalAllocated : 0));

        // Get active bids
        if (load.getBids() != null) {
            dto.setActiveBids(load.getBids().stream()
                    .filter(bid -> bid.getStatus() == Bid.BidStatus.PENDING)
                    .map(this::convertBidToDTO)
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    private BidDTO convertBidToDTO(Bid bid) {
        BidDTO dto = new BidDTO();
        dto.setBidId(bid.getBidId());
        dto.setLoadId(bid.getLoadId());
        dto.setTransporterId(bid.getTransporterId());
        dto.setProposedRate(bid.getProposedRate());
        dto.setTrucksOffered(bid.getTrucksOffered());
        dto.setStatus(bid.getStatus());
        dto.setSubmittedAt(bid.getSubmittedAt());
        return dto;
    }
}



