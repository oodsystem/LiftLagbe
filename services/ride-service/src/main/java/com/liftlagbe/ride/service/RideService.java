package com.liftlagbe.ride.service;

import com.liftlagbe.ride.domain.DriverAvailability;
import com.liftlagbe.ride.domain.DriverAvailabilityStatus;
import com.liftlagbe.ride.domain.Ride;
import com.liftlagbe.ride.domain.RideStatus;
import com.liftlagbe.ride.dto.ActiveSharingRequestResponse;
import com.liftlagbe.ride.dto.AcceptedSharingRideResponse;
import com.liftlagbe.ride.dto.AvailabilityRequest;
import com.liftlagbe.ride.dto.AvailabilityResponse;
import com.liftlagbe.ride.dto.CreateRideRequest;
import com.liftlagbe.ride.dto.InitializeRideSettlementRequest;
import com.liftlagbe.ride.dto.PassengerWeightRequest;
import com.liftlagbe.ride.dto.RideResponse;
import com.liftlagbe.ride.dto.SharingPassengerWeightResponse;
import com.liftlagbe.ride.dto.CreateNotificationRequest;
import com.liftlagbe.ride.exception.RideException;
import com.liftlagbe.ride.repository.DriverAvailabilityRepository;
import com.liftlagbe.ride.repository.RideRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class RideService {
    private static final List<RideStatus> ACTIVE_RIDE_STATUSES = List.of(
            RideStatus.ACCEPTED,
            RideStatus.SHARING_OPEN,
            RideStatus.IN_PROGRESS
    );

    private final RideRepository rideRepository;
    private final DriverAvailabilityRepository availabilityRepository;
    private final ActiveSharingRequestClient activeSharingRequestClient;
    private final SharingHistoryClient sharingHistoryClient;
    private final SharingRosterClient sharingRosterClient;
    private final PaymentSettlementClient paymentSettlementClient;
    private final NotificationClient notificationClient;

    public RideService(
            RideRepository rideRepository,
            DriverAvailabilityRepository availabilityRepository,
            ActiveSharingRequestClient activeSharingRequestClient,
            SharingHistoryClient sharingHistoryClient,
            SharingRosterClient sharingRosterClient,
            PaymentSettlementClient paymentSettlementClient,
            NotificationClient notificationClient
    ) {
        this.rideRepository = rideRepository;
        this.availabilityRepository = availabilityRepository;
        this.activeSharingRequestClient = activeSharingRequestClient;
        this.sharingHistoryClient = sharingHistoryClient;
        this.sharingRosterClient = sharingRosterClient;
        this.paymentSettlementClient = paymentSettlementClient;
        this.notificationClient = notificationClient;
    }

    @Transactional
    public RideResponse createRide(UUID passengerId, CreateRideRequest request, String authorization) {
        if (rideRepository.existsByPassengerIdAndStatusIn(passengerId, ACTIVE_RIDE_STATUSES)) {
            throw activeRideConflict();
        }
        if (rideRepository.existsByPassengerIdAndStatus(passengerId, RideStatus.REQUESTED)) {
            throw new RideException(
                    HttpStatus.CONFLICT,
                    "You already have a pending ride request. Wait for it to be accepted or cancel it first."
            );
        }
        if (paymentSettlementClient.hasOutstandingPassengerPayments(authorization)) {
            throw new RideException(
                    HttpStatus.CONFLICT,
                    "Pay your outstanding ride balance before requesting another ride"
            );
        }

        Optional<ActiveSharingRequestResponse> activeSharingRequest =
                activeSharingRequestClient.getAcceptedRequest(authorization);
        if (activeSharingRequest.isPresent()) {
            Ride activeSharingRide = rideRepository.findById(activeSharingRequest.get().rideId())
                    .orElseThrow(() -> new RideException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "Could not verify the active seat-sharing ride"
                    ));
            if (!hasRideEnded(activeSharingRide.getStatus())) {
                throw activeRideConflict();
            }
        }

        Ride ride = new Ride();
        ride.setPassengerId(passengerId);
        ride.setPickup(request.pickup().trim());
        ride.setDestination(request.destination().trim());
        ride.setDepartureTime(request.departureTime());
        ride.setProposedFare(request.proposedFare().setScale(2, RoundingMode.HALF_UP));
        ride.setStatus(RideStatus.REQUESTED);
        Ride savedRide = rideRepository.save(ride);
        for (DriverAvailability availability : availabilityRepository.findByStatus(DriverAvailabilityStatus.ACTIVE)) {
            notificationClient.create(
                    new CreateNotificationRequest(
                            availability.getDriverId(),
                            "New ride request",
                            savedRide.getPickup() + " to " + savedRide.getDestination(),
                            "RIDE_REQUEST_CREATED"
                    ),
                    authorization
            );
        }
        return toResponse(savedRide);
    }

    private RideException activeRideConflict() {
        return new RideException(
                HttpStatus.CONFLICT,
                "You are already in an active ride and cannot request another until it ends"
        );
    }

    private boolean hasRideEnded(RideStatus status) {
        return status == RideStatus.COMPLETED
                || status == RideStatus.CANCELLED
                || status == RideStatus.REJECTED;
    }

    @Transactional(readOnly = true)
    public List<RideResponse> availableRides() {
        return rideRepository.findByStatus(RideStatus.REQUESTED).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RideResponse> availableSharingRides() {
        return rideRepository.findByStatus(RideStatus.SHARING_OPEN).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<RideResponse> currentRide(UUID userId, boolean driver, String authorization) {
        Optional<Ride> currentRide = driver
                ? rideRepository.findFirstByDriverIdAndStatusInOrderByDepartureTimeDesc(
                        userId,
                        ACTIVE_RIDE_STATUSES
                )
                : rideRepository.findFirstByPassengerIdAndStatusInOrderByDepartureTimeDesc(
                        userId,
                        ACTIVE_RIDE_STATUSES
                );
        if (currentRide.isPresent() || driver) {
            return currentRide.map(this::toResponse);
        }

        return activeSharingRequestClient.getAcceptedRequest(authorization)
                .flatMap(request -> rideRepository.findById(request.rideId()))
                .filter(ride -> ACTIVE_RIDE_STATUSES.contains(ride.getStatus()))
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public RideStatus sharingRideStatus(UUID rideId) {
        return rideRepository.findById(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"))
                .getStatus();
    }

    @Transactional(readOnly = true)
    public void verifyAssignedDriver(UUID driverId, UUID rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        requireDriver(ride, driverId);
    }

    @Transactional(readOnly = true)
    public List<RideResponse> passengerHistory(UUID passengerId, String authorization) {
        Map<UUID, Ride> rides = new LinkedHashMap<>();
        rideRepository.findByPassengerIdOrderByDepartureTimeDesc(passengerId)
                .forEach(ride -> rides.put(ride.getId(), ride));
        List<UUID> sharedRideIds = sharingHistoryClient.getPassengerRideHistory(authorization).stream()
                .map(AcceptedSharingRideResponse::rideId)
                .toList();
        rideRepository.findAllById(sharedRideIds).stream()
                .filter(ride -> ride.getStatus() == RideStatus.COMPLETED
                        || ACTIVE_RIDE_STATUSES.contains(ride.getStatus()))
                .forEach(ride -> rides.put(ride.getId(), ride));
        return rides.values().stream()
                .sorted(Comparator.comparing(Ride::getDepartureTime).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RideResponse> driverHistory(UUID driverId) {
        return rideRepository.findByDriverIdOrderByDepartureTimeDesc(driverId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RideResponse> adminRideHistory() {
        return rideRepository.findAllByOrderByDepartureTimeDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse driverAvailability(UUID driverId) {
        DriverAvailability availability = availabilityRepository.findById(driverId)
                .orElseGet(() -> new DriverAvailability(driverId));
        return new AvailabilityResponse(driverId, availability.getStatus());
    }

    @Transactional
    public RideResponse acceptRide(UUID driverId, UUID rideId, String authorization) {
        DriverAvailability availability = availabilityRepository.findByDriverIdForUpdate(driverId)
                .orElseGet(() -> availabilityRepository.save(new DriverAvailability(driverId)));
        if (availability.getStatus() != DriverAvailabilityStatus.ACTIVE) {
            throw new RideException(HttpStatus.CONFLICT, "Only ACTIVE drivers can accept rides");
        }
        if (rideRepository.existsByDriverIdAndStatusIn(driverId, ACTIVE_RIDE_STATUSES)) {
            throw new RideException(HttpStatus.CONFLICT, "Complete your current ride before accepting another");
        }

        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (ride.getStatus() != RideStatus.REQUESTED) {
            throw new RideException(HttpStatus.CONFLICT, "Ride is no longer available");
        }

        ride.setDriverId(driverId);
        ride.setStatus(RideStatus.ACCEPTED);
        availability.setStatus(DriverAvailabilityStatus.BUSY);
        Ride acceptedRide = rideRepository.save(ride);
        List<Ride> otherPendingRequests = rideRepository.findByPassengerIdAndStatusAndIdNot(
                acceptedRide.getPassengerId(),
                RideStatus.REQUESTED,
                acceptedRide.getId()
        );
        otherPendingRequests.forEach(pendingRide -> pendingRide.setStatus(RideStatus.CANCELLED));
        if (!otherPendingRequests.isEmpty()) {
            rideRepository.saveAll(otherPendingRequests);
        }
        notificationClient.create(
                new CreateNotificationRequest(
                        acceptedRide.getPassengerId(),
                        "Ride accepted",
                        "A driver accepted your ride request.",
                        "RIDE_ACCEPTED"
                ),
                authorization
        );
        return toResponse(acceptedRide);
    }

    @Transactional
    public RideResponse rejectRide(UUID driverId, UUID rideId, String authorization) {
        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (ride.getStatus() != RideStatus.REQUESTED) {
            throw new RideException(HttpStatus.CONFLICT, "Ride is no longer available");
        }
        ride.setDriverId(driverId);
        ride.setStatus(RideStatus.REJECTED);
        Ride rejectedRide = rideRepository.save(ride);
        notificationClient.create(
                new CreateNotificationRequest(
                        rejectedRide.getPassengerId(),
                        "Ride request declined",
                        "The driver declined your ride request.",
                        "RIDE_REJECTED"
                ),
                authorization
        );
        return toResponse(rejectedRide);
    }

    @Transactional
    public RideResponse openSharing(UUID passengerId, UUID rideId) {
        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        requirePassenger(ride, passengerId);
        if (ride.getStatus() == RideStatus.SHARING_OPEN) {
            return toResponse(ride);
        }
        if (ride.getStatus() != RideStatus.ACCEPTED) {
            throw new RideException(HttpStatus.CONFLICT, "Ride must be accepted before sharing opens");
        }
        ride.setStatus(RideStatus.SHARING_OPEN);
        return toResponse(rideRepository.save(ride));
    }

    @Transactional
    public RideResponse startRide(UUID driverId, UUID rideId, String authorization) {
        Ride initialRide = rideRepository.findById(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        requireDriver(initialRide, driverId);
        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        requireDriver(ride, driverId);
        if (ride.getStatus() != RideStatus.ACCEPTED && ride.getStatus() != RideStatus.SHARING_OPEN) {
            throw new RideException(HttpStatus.CONFLICT, "Ride cannot start from its current status");
        }
        ride.setStatus(RideStatus.IN_PROGRESS);
        Ride startedRide = rideRepository.save(ride);
        List<SharingPassengerWeightResponse> passengers = passengerWeights(startedRide, authorization);
        notifyPassengers(passengers, "Ride started", "Your ride is now in progress.", "RIDE_STARTED", authorization);
        return toResponse(startedRide);
    }

    @Transactional
    public RideResponse completeRide(UUID driverId, UUID rideId, String authorization) {
        Ride initialRide = rideRepository.findById(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        requireDriver(initialRide, driverId);
        if (initialRide.getStatus() != RideStatus.IN_PROGRESS) {
            throw new RideException(HttpStatus.CONFLICT, "Only an in-progress ride can be completed");
        }
        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        requireDriver(ride, driverId);
        if (ride.getStatus() != RideStatus.IN_PROGRESS) {
            throw new RideException(HttpStatus.CONFLICT, "Only an in-progress ride can be completed");
        }
        ride.setStatus(RideStatus.COMPLETED);
        DriverAvailability availability = availabilityRepository.findByDriverIdForUpdate(driverId)
                .orElseThrow(() -> new RideException(HttpStatus.CONFLICT, "Driver availability is missing"));
        availability.setStatus(DriverAvailabilityStatus.ACTIVE);
        Ride completedRide = rideRepository.save(ride);
        List<SharingPassengerWeightResponse> passengers = passengerWeights(completedRide, authorization);
        paymentSettlementClient.initializeSettlement(
                new InitializeRideSettlementRequest(
                        completedRide.getId(),
                        driverId,
                        completedRide.getProposedFare(),
                        passengers.stream()
                                .map(passenger -> new PassengerWeightRequest(
                                        passenger.passengerId(),
                                        passenger.weight()
                                ))
                                .toList()
                ),
                authorization
        );
        notifyPassengers(
                passengers,
                "Ride completed",
                "Your ride has ended. You can now record your cash payment.",
                "RIDE_COMPLETED",
                authorization
        );
        return toResponse(completedRide);
    }

    private List<SharingPassengerWeightResponse> passengerWeights(Ride ride, String authorization) {
        List<SharingPassengerWeightResponse> passengers =
                sharingRosterClient.getAcceptedPassengers(ride.getId(), authorization);
        if (!passengers.isEmpty()) {
            return passengers;
        }
        return List.of(new SharingPassengerWeightResponse(ride.getPassengerId(), 40));
    }

    private void notifyPassengers(
            List<SharingPassengerWeightResponse> passengers,
            String title,
            String message,
            String type,
            String authorization
    ) {
        passengers.stream()
                .map(SharingPassengerWeightResponse::passengerId)
                .distinct()
                .forEach(passengerId -> notificationClient.create(
                        new CreateNotificationRequest(passengerId, title, message, type),
                        authorization
                ));
    }

    @Transactional
    public RideResponse cancelRide(UUID callerId, UUID rideId) {
        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new RideException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (!callerId.equals(ride.getPassengerId()) && !callerId.equals(ride.getDriverId())) {
            throw new RideException(HttpStatus.FORBIDDEN, "Caller cannot cancel this ride");
        }
        if (ride.getStatus() != RideStatus.REQUESTED
                && ride.getStatus() != RideStatus.ACCEPTED
                && ride.getStatus() != RideStatus.SHARING_OPEN) {
            throw new RideException(HttpStatus.CONFLICT, "Ride cannot be cancelled from its current status");
        }
        ride.setStatus(RideStatus.CANCELLED);
        if (ride.getDriverId() != null) {
            DriverAvailability availability = availabilityRepository.findByDriverIdForUpdate(ride.getDriverId())
                    .orElseThrow(() -> new RideException(HttpStatus.CONFLICT, "Driver availability is missing"));
            availability.setStatus(DriverAvailabilityStatus.ACTIVE);
        }
        return toResponse(rideRepository.save(ride));
    }

    @Transactional
    public AvailabilityResponse updateAvailability(UUID driverId, AvailabilityRequest request) {
        if (request.status() == DriverAvailabilityStatus.BUSY) {
            throw new RideException(HttpStatus.BAD_REQUEST, "BUSY is managed by ride acceptance");
        }
        DriverAvailability availability = availabilityRepository.findByDriverIdForUpdate(driverId)
                .orElseGet(() -> availabilityRepository.save(new DriverAvailability(driverId)));
        if (availability.getStatus() == DriverAvailabilityStatus.BUSY) {
            throw new RideException(HttpStatus.CONFLICT, "Availability cannot be changed while a ride is active");
        }
        availability.setStatus(request.status());
        return new AvailabilityResponse(driverId, availabilityRepository.save(availability).getStatus());
    }

    private void requirePassenger(Ride ride, UUID passengerId) {
        if (!passengerId.equals(ride.getPassengerId())) {
            throw new RideException(HttpStatus.FORBIDDEN, "Caller is not the ride passenger");
        }
    }

    private void requireDriver(Ride ride, UUID driverId) {
        if (!driverId.equals(ride.getDriverId())) {
            throw new RideException(HttpStatus.FORBIDDEN, "Caller is not the accepted driver");
        }
    }

    private RideResponse toResponse(Ride ride) {
        return new RideResponse(
                ride.getId(),
                ride.getPassengerId(),
                ride.getDriverId(),
                ride.getPickup(),
                ride.getDestination(),
                ride.getDepartureTime(),
                ride.getProposedFare(),
                ride.getStatus()
        );
    }
}
