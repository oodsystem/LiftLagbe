package com.liftlagbe.sharing.service;

import com.liftlagbe.sharing.domain.OfferedSeat;
import com.liftlagbe.sharing.domain.PassengerSeat;
import com.liftlagbe.sharing.domain.RideManifest;
import com.liftlagbe.sharing.domain.SharingRequest;
import com.liftlagbe.sharing.domain.SharingStatus;
import com.liftlagbe.sharing.dto.ManifestResponse;
import com.liftlagbe.sharing.dto.ActiveSharingRequestResponse;
import com.liftlagbe.sharing.dto.AcceptedSharingRideResponse;
import com.liftlagbe.sharing.dto.SharingPassengerWeightResponse;
import com.liftlagbe.sharing.dto.SharingConfigurationRequest;
import com.liftlagbe.sharing.dto.SharingDecisionRequest;
import com.liftlagbe.sharing.dto.SharingRequestRecord;
import com.liftlagbe.sharing.dto.SharingRequestResponse;
import com.liftlagbe.sharing.exception.SharingException;
import com.liftlagbe.sharing.repository.OfferedSeatRepository;
import com.liftlagbe.sharing.repository.RideManifestRepository;
import com.liftlagbe.sharing.repository.SharingRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class SharingService {
    private final RideManifestRepository manifestRepository;
    private final OfferedSeatRepository offeredSeatRepository;
    private final SharingRequestRepository sharingRequestRepository;
    private final RideStatusClient rideStatusClient;
    private final PassengerPaymentClient passengerPaymentClient;

    public SharingService(
            RideManifestRepository manifestRepository,
            OfferedSeatRepository offeredSeatRepository,
            SharingRequestRepository sharingRequestRepository,
            RideStatusClient rideStatusClient,
            PassengerPaymentClient passengerPaymentClient
    ) {
        this.manifestRepository = manifestRepository;
        this.offeredSeatRepository = offeredSeatRepository;
        this.sharingRequestRepository = sharingRequestRepository;
        this.rideStatusClient = rideStatusClient;
        this.passengerPaymentClient = passengerPaymentClient;
    }

    @Transactional
    public ManifestResponse selectPrimarySeat(UUID rideId, UUID passengerId, PassengerSeat seat) {
        if (!seat.canBePrimarySeat()) {
            throw sharing(HttpStatus.BAD_REQUEST, "Rear-middle cannot be selected as the primary seat");
        }
        RideManifest manifest = manifestRepository.findByRideIdForUpdate(rideId)
                .orElseGet(() -> manifestRepository.save(new RideManifest(rideId, passengerId)));
        requirePrimary(manifest, passengerId);
        if (manifest.isSharingEnabled()) {
            throw sharing(HttpStatus.CONFLICT, "Primary seat cannot change after sharing is enabled");
        }
        manifest.setPrimarySeat(seat);
        return toManifest(manifestRepository.save(manifest));
    }

    @Transactional
    public ManifestResponse configureSharing(
            UUID rideId,
            UUID passengerId,
            SharingConfigurationRequest request
    ) {
        RideManifest manifest = manifestRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Ride manifest not found"));
        requirePrimary(manifest, passengerId);
        if (manifest.getPrimarySeat() == null) {
            throw sharing(HttpStatus.BAD_REQUEST, "Primary passenger must select a seat first");
        }

        Set<PassengerSeat> offered = EnumSet.copyOf(request.offeredSeats());
        if (offered.size() > 3) {
            throw sharing(HttpStatus.BAD_REQUEST, "A ride cannot offer more than three passenger seats");
        }
        if (offered.contains(manifest.getPrimarySeat())) {
            throw sharing(HttpStatus.BAD_REQUEST, "Primary passenger seat cannot be offered");
        }
        if (offered.contains(PassengerSeat.REAR_MIDDLE) && offered.size() == 1) {
            throw sharing(HttpStatus.BAD_REQUEST, "Rear-middle cannot be the only offered seat");
        }
        if (!request.enabled() && !offered.isEmpty()) {
            throw sharing(HttpStatus.BAD_REQUEST, "Disabled sharing cannot include offered seats");
        }
        if (request.enabled() && offered.isEmpty()) {
            throw sharing(HttpStatus.BAD_REQUEST, "Enabled sharing must offer at least one seat");
        }

        offeredSeatRepository.deleteByRideId(rideId);
        for (PassengerSeat seat : offered) {
            offeredSeatRepository.save(new OfferedSeat(rideId, seat));
        }
        manifest.setSharingEnabled(request.enabled());
        return toManifest(manifestRepository.save(manifest));
    }

    @Transactional
    public SharingRequestResponse createSharingRequest(
            UUID rideId,
            UUID passengerId,
            SharingRequestRecord request,
            String authorization
    ) {
        RideManifest manifest = manifestRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Ride manifest not found"));
        if (!manifest.isSharingEnabled()) {
            throw sharing(HttpStatus.CONFLICT, "Seat sharing is not enabled for this ride");
        }
        if (passengerId.equals(manifest.getPrimaryPassengerId())) {
            throw sharing(HttpStatus.BAD_REQUEST, "Primary passenger cannot join their own ride");
        }
        if (passengerPaymentClient.hasOutstandingPayments(authorization)) {
            throw sharing(
                    HttpStatus.CONFLICT,
                    "Pay your outstanding ride balance before requesting another ride"
            );
        }
        if (rideStatusClient.getStatus(rideId, authorization) != RideLifecycleStatus.SHARING_OPEN) {
            throw sharing(HttpStatus.CONFLICT, "Ride is not open for seat-sharing requests");
        }
        if (sharingRequestRepository.findByRideIdAndPassengerId(rideId, passengerId).isPresent()) {
            throw sharing(HttpStatus.CONFLICT, "Passenger already has a sharing request for this ride");
        }
        if (!findActiveRequests(passengerId, authorization).isEmpty()) {
            throw sharing(
                    HttpStatus.CONFLICT,
                    "Passenger already has a pending or accepted seat request; wait until it is rejected or the ride ends"
            );
        }
        if (!offeredSeatRepository.existsById(
                new OfferedSeat.OfferedSeatId(rideId, request.seat()))) {
            throw sharing(HttpStatus.BAD_REQUEST, "Seat is not offered for sharing");
        }
        if (sharingRequestRepository.existsByRideIdAndSeatAndStatus(
                rideId, request.seat(), SharingStatus.ACCEPTED)) {
            throw sharing(HttpStatus.CONFLICT, "Seat is already occupied");
        }

        SharingRequest sharingRequest =
                new SharingRequest(rideId, passengerId, request.seat());
        return toRequestResponse(sharingRequestRepository.save(sharingRequest));
    }

    @Transactional
    public Optional<SharingRequestResponse> getPassengerRequest(
            UUID rideId,
            UUID passengerId,
            String authorization
    ) {
        return sharingRequestRepository.findByRideIdAndPassengerId(rideId, passengerId)
                .map(request -> refreshEndedRequest(request, authorization))
                .map(this::toRequestResponse);
    }

    @Transactional
    public Optional<SharingRequestResponse> getActivePassengerRequest(
            UUID passengerId,
            String authorization
    ) {
        return findActiveRequests(passengerId, authorization).stream()
                .findFirst()
                .map(this::toRequestResponse);
    }

    @Transactional(readOnly = true)
    public Optional<ActiveSharingRequestResponse> getAcceptedPassengerRequest(UUID passengerId) {
        return sharingRequestRepository.findByPassengerIdAndStatusIn(
                        passengerId,
                        List.of(SharingStatus.ACCEPTED)
                ).stream()
                .findFirst()
                .map(request -> new ActiveSharingRequestResponse(
                        request.getRideId(),
                        request.getStatus().name()
                ));
    }

    @Transactional(readOnly = true)
    public List<AcceptedSharingRideResponse> getPassengerRideHistory(UUID passengerId) {
        return sharingRequestRepository.findByPassengerIdAndStatusIn(
                        passengerId,
                        List.of(SharingStatus.ACCEPTED, SharingStatus.COMPLETED)
                ).stream()
                .map(request -> new AcceptedSharingRideResponse(
                        request.getRideId(),
                        request.getStatus().name()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SharingPassengerWeightResponse> getAcceptedRidePassengers(
            UUID rideId,
            String authorization
    ) {
        Optional<RideManifest> manifest = manifestRepository.findById(rideId);
        if (manifest.isEmpty()) {
            return List.of();
        }

        rideStatusClient.verifyAssignedDriver(rideId, authorization);
        List<SharingPassengerWeightResponse> passengers = new ArrayList<>();
        PassengerSeat primarySeat = manifest.get().getPrimarySeat();
        passengers.add(new SharingPassengerWeightResponse(
                manifest.get().getPrimaryPassengerId(),
                primarySeat == null ? 40 : primarySeat.getBaseWeight()
        ));
        passengers.addAll(sharingRequestRepository.findByRideId(rideId).stream()
                .filter(request -> request.getStatus() == SharingStatus.ACCEPTED)
                .map(request -> new SharingPassengerWeightResponse(
                        request.getPassengerId(),
                        request.getSeat().getBaseWeight()
                ))
                .toList());
        return List.copyOf(passengers);
    }

    @Transactional
    public ManifestResponse decideSharingRequest(
            UUID rideId,
            UUID primaryPassengerId,
            UUID requestId,
            SharingDecisionRequest decision,
            String authorization
    ) {
        RideManifest manifest = manifestRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Ride manifest not found"));
        requirePrimary(manifest, primaryPassengerId);

        SharingRequest sharingRequest = sharingRequestRepository.findById(requestId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Sharing request not found"));
        if (!sharingRequest.getRideId().equals(rideId)) {
            throw sharing(HttpStatus.CONFLICT, "Sharing request belongs to another ride");
        }
        if (sharingRequest.getStatus() != SharingStatus.PENDING) {
            throw sharing(HttpStatus.CONFLICT, "Sharing request has already been decided");
        }
        if (decision.status() != SharingStatus.ACCEPTED
                && decision.status() != SharingStatus.REJECTED) {
            throw sharing(HttpStatus.BAD_REQUEST, "Decision must be ACCEPTED or REJECTED");
        }
        if (decision.status() == SharingStatus.ACCEPTED
                && rideStatusClient.getStatus(rideId, authorization) != RideLifecycleStatus.SHARING_OPEN) {
            throw sharing(HttpStatus.CONFLICT, "Seat requests cannot be accepted after the ride starts");
        }
        if (decision.status() == SharingStatus.ACCEPTED
                && sharingRequestRepository.existsByRideIdAndSeatAndStatus(
                        rideId, sharingRequest.getSeat(), SharingStatus.ACCEPTED)) {
            throw sharing(HttpStatus.CONFLICT, "Seat is already occupied");
        }
        sharingRequest.setStatus(decision.status());
        sharingRequestRepository.save(sharingRequest);
        return toManifest(manifest);
    }

    @Transactional
    public ManifestResponse cancelSharingRequest(UUID rideId, UUID passengerId) {
        RideManifest manifest = manifestRepository.findByRideIdForUpdate(rideId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Ride manifest not found"));
        SharingRequest sharingRequest = sharingRequestRepository
                .findByRideIdAndPassengerId(rideId, passengerId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Sharing request not found"));
        if (sharingRequest.getStatus() == SharingStatus.CANCELLED
                || sharingRequest.getStatus() == SharingStatus.REJECTED
                || sharingRequest.getStatus() == SharingStatus.COMPLETED) {
            throw sharing(HttpStatus.CONFLICT, "Sharing request is already closed");
        }
        if (sharingRequest.getStatus() == SharingStatus.ACCEPTED) {
            throw sharing(HttpStatus.CONFLICT, "Accepted seat requests remain active until the ride ends");
        }
        sharingRequest.setStatus(SharingStatus.CANCELLED);
        sharingRequestRepository.save(sharingRequest);
        return toManifest(manifest);
    }

    @Transactional(readOnly = true)
    public ManifestResponse getManifest(UUID rideId) {
        RideManifest manifest = manifestRepository.findById(rideId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Ride manifest not found"));
        return toManifest(manifest);
    }

    @Transactional(readOnly = true)
    public List<SharingRequestResponse> getRequests(UUID rideId, UUID callerId) {
        RideManifest manifest = manifestRepository.findById(rideId)
                .orElseThrow(() -> sharing(HttpStatus.NOT_FOUND, "Ride manifest not found"));
        requirePrimary(manifest, callerId);
        return sharingRequestRepository.findByRideId(rideId).stream()
                .map(this::toRequestResponse)
                .toList();
    }

    private ManifestResponse toManifest(RideManifest manifest) {
        List<PassengerSeat> offered = offeredSeatRepository.findByRideId(manifest.getRideId()).stream()
                .map(OfferedSeat::getSeat)
                .sorted(Comparator.comparing(Enum::name))
                .toList();
        List<ManifestResponse.SeatOccupantResponse> occupants = new ArrayList<>();
        occupants.add(new ManifestResponse.SeatOccupantResponse(
                manifest.getPrimaryPassengerId(),
                manifest.getPrimarySeat(),
                SharingStatus.ACCEPTED
        ));
        occupants.addAll(sharingRequestRepository.findByRideId(manifest.getRideId()).stream()
                .filter(request -> request.getStatus() == SharingStatus.ACCEPTED)
                .map(request -> new ManifestResponse.SeatOccupantResponse(
                        request.getPassengerId(),
                        request.getSeat(),
                        request.getStatus()
                ))
                .toList());
        return new ManifestResponse(
                manifest.getRideId(),
                manifest.getPrimaryPassengerId(),
                manifest.getPrimarySeat(),
                manifest.isSharingEnabled(),
                offered,
                occupants
        );
    }

    private SharingRequestResponse toRequestResponse(SharingRequest request) {
        return new SharingRequestResponse(
                request.getId(),
                request.getRideId(),
                request.getPassengerId(),
                request.getSeat(),
                request.getStatus()
        );
    }

    private List<SharingRequest> findActiveRequests(UUID passengerId, String authorization) {
        List<SharingRequest> activeRequests = sharingRequestRepository.findByPassengerIdAndStatusIn(
                passengerId,
                List.of(SharingStatus.PENDING, SharingStatus.ACCEPTED)
        );
        for (SharingRequest request : activeRequests) {
            refreshEndedRequest(request, authorization);
        }
        return sharingRequestRepository.findByPassengerIdAndStatusIn(
                passengerId,
                List.of(SharingStatus.PENDING, SharingStatus.ACCEPTED)
        );
    }

    private SharingRequest refreshEndedRequest(SharingRequest request, String authorization) {
        if (request.getStatus() != SharingStatus.PENDING && request.getStatus() != SharingStatus.ACCEPTED) {
            return request;
        }
        RideLifecycleStatus rideStatus = rideStatusClient.getStatus(request.getRideId(), authorization);
        if (request.getStatus() == SharingStatus.ACCEPTED
                && rideStatus == RideLifecycleStatus.COMPLETED) {
            request.setStatus(SharingStatus.COMPLETED);
            return sharingRequestRepository.save(request);
        }
        if (rideStatus.hasEnded()) {
            request.setStatus(SharingStatus.CANCELLED);
            return sharingRequestRepository.save(request);
        }
        if (request.getStatus() == SharingStatus.PENDING
                && rideStatus != RideLifecycleStatus.SHARING_OPEN) {
            request.setStatus(SharingStatus.CANCELLED);
            return sharingRequestRepository.save(request);
        }
        return request;
    }

    private void requirePrimary(RideManifest manifest, UUID passengerId) {
        if (!manifest.getPrimaryPassengerId().equals(passengerId)) {
            throw sharing(HttpStatus.FORBIDDEN, "Caller is not the primary passenger");
        }
    }

    private SharingException sharing(HttpStatus status, String message) {
        return new SharingException(status, message);
    }
}
