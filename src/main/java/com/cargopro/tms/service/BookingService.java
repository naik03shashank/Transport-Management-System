package com.cargopro.tms.service;

import com.cargopro.tms.dto.BookingDTO;
import com.cargopro.tms.dto.CreateBookingRequest;
import com.cargopro.tms.entity.Bid;
import com.cargopro.tms.entity.Booking;
import com.cargopro.tms.entity.Load;
import com.cargopro.tms.entity.Transporter;
import com.cargopro.tms.exception.InsufficientCapacityException;
import com.cargopro.tms.exception.InvalidStatusTransitionException;
import com.cargopro.tms.exception.LoadAlreadyBookedException;
import com.cargopro.tms.exception.ResourceNotFoundException;
import com.cargopro.tms.repository.BidRepository;
import com.cargopro.tms.repository.BookingRepository;
import com.cargopro.tms.repository.LoadRepository;
import com.cargopro.tms.repository.TransporterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BidRepository bidRepository;
    private final LoadRepository loadRepository;
    private final TransporterRepository transporterRepository;
    private final LoadService loadService;

    @Transactional
    public BookingDTO createBooking(CreateBookingRequest request) {
        Bid bid = bidRepository.findById(request.getBidId())
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found with id: " + request.getBidId()));

        if (bid.getStatus() != Bid.BidStatus.PENDING) {
            throw new InvalidStatusTransitionException("Can only accept PENDING bids");
        }

        Load load = loadRepository.findById(bid.getLoadId())
                .orElseThrow(() -> new ResourceNotFoundException("Load not found"));

        if (load.getStatus() == Load.LoadStatus.CANCELLED || load.getStatus() == Load.LoadStatus.BOOKED) {
            throw new InvalidStatusTransitionException("Cannot book on a load with status: " + load.getStatus());
        }

        Transporter transporter = transporterRepository.findById(bid.getTransporterId())
                .orElseThrow(() -> new ResourceNotFoundException("Transporter not found"));

        // Rule 1: Capacity Validation - Check if transporter still has capacity
        Integer availableTrucks = transporter.getAvailableTrucksForType(load.getTruckType());
        if (availableTrucks < bid.getTrucksOffered()) {
            throw new InsufficientCapacityException(
                    String.format("Insufficient capacity. Available: %d, Requested: %d", availableTrucks, bid.getTrucksOffered())
            );
        }

        // Rule 3: Multi-Truck Allocation - Check remaining trucks
        Integer totalAllocated = bookingRepository.getTotalAllocatedTrucksForLoad(load.getLoadId());
        int remainingTrucks = load.getNoOfTrucks() - (totalAllocated != null ? totalAllocated : 0);
        
        if (remainingTrucks <= 0) {
            throw new LoadAlreadyBookedException("Load is fully allocated");
        }

        int trucksToAllocate = Math.min(bid.getTrucksOffered(), remainingTrucks);

        try {
            // Rule 4: Concurrent Booking Prevention - Use optimistic locking
            // Deduct trucks from transporter
            transporter.deductTrucks(load.getTruckType(), trucksToAllocate);
            transporterRepository.save(transporter);

            // Create booking
            Booking booking = new Booking();
            booking.setLoad(load);
            booking.setBid(bid);
            booking.setTransporter(transporter);
            booking.setAllocatedTrucks(trucksToAllocate);
            booking.setFinalRate(bid.getProposedRate());
            booking.setStatus(Booking.BookingStatus.CONFIRMED);

            Booking saved = bookingRepository.save(booking);

            // Update bid status
            bid.setStatus(Bid.BidStatus.ACCEPTED);
            bidRepository.save(bid);

            // Rule 3: Update load status to BOOKED if fully allocated
            loadService.updateLoadStatusToBooked(load.getLoadId());

            return convertToDTO(saved);
        } catch (ObjectOptimisticLockingFailureException e) {
            // Rule 4: Handle concurrent booking attempts
            throw new LoadAlreadyBookedException("Load was modified concurrently. Please try again.");
        }
    }

    public BookingDTO getBookingById(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
        return convertToDTO(booking);
    }

    @Transactional
    public BookingDTO cancelBooking(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new InvalidStatusTransitionException("Booking is already CANCELLED");
        }

        if (booking.getStatus() == Booking.BookingStatus.COMPLETED) {
            throw new InvalidStatusTransitionException("Cannot cancel a COMPLETED booking");
        }

        // Rule 1: Restore trucks to transporter
        Transporter transporter = transporterRepository.findById(booking.getTransporterId())
                .orElseThrow(() -> new ResourceNotFoundException("Transporter not found"));

        Load load = loadRepository.findById(booking.getLoadId())
                .orElseThrow(() -> new ResourceNotFoundException("Load not found"));

        transporter.addTrucks(load.getTruckType(), booking.getAllocatedTrucks());
        transporterRepository.save(transporter);

        // Update booking status
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);

        // Update bid status back to PENDING
        Bid bid = bidRepository.findById(booking.getBidId())
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found"));
        bid.setStatus(Bid.BidStatus.PENDING);
        bidRepository.save(bid);

        // Rule 2: Update load status - if it was BOOKED, change back to OPEN_FOR_BIDS
        if (load.getStatus() == Load.LoadStatus.BOOKED) {
            Integer totalAllocated = bookingRepository.getTotalAllocatedTrucksForLoad(load.getLoadId());
            if (totalAllocated == null || totalAllocated < load.getNoOfTrucks()) {
                load.setStatus(Load.LoadStatus.OPEN_FOR_BIDS);
                loadRepository.save(load);
            }
        }

        return convertToDTO(saved);
    }

    private BookingDTO convertToDTO(Booking booking) {
        BookingDTO dto = new BookingDTO();
        dto.setBookingId(booking.getBookingId());
        dto.setLoadId(booking.getLoadId());
        dto.setBidId(booking.getBidId());
        dto.setTransporterId(booking.getTransporterId());
        dto.setAllocatedTrucks(booking.getAllocatedTrucks());
        dto.setFinalRate(booking.getFinalRate());
        dto.setStatus(booking.getStatus());
        dto.setBookedAt(booking.getBookedAt());

        // Fetch transporter details
        Transporter transporter = transporterRepository.findById(booking.getTransporterId()).orElse(null);
        if (transporter != null) {
            dto.setTransporterCompanyName(transporter.getCompanyName());
        }

        return dto;
    }
}



