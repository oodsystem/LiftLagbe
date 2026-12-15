package com.liftlagbe.sharing.repository;

import com.liftlagbe.sharing.domain.PassengerSeat;
import com.liftlagbe.sharing.domain.SharingRequest;
import com.liftlagbe.sharing.domain.SharingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SharingRequestRepository extends JpaRepository<SharingRequest, UUID> {
    List<SharingRequest> findByRideId(UUID rideId);

    Optional<SharingRequest> findByRideIdAndPassengerId(UUID rideId, UUID passengerId);

    List<SharingRequest> findByPassengerIdAndStatusIn(
            UUID passengerId,
            Collection<SharingStatus> statuses
    );

    Optional<SharingRequest> findByRideIdAndSeatAndStatus(UUID rideId, PassengerSeat seat, SharingStatus status);

    boolean existsByRideIdAndSeatAndStatus(UUID rideId, PassengerSeat seat, SharingStatus status);
}
