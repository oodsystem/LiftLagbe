package com.liftlagbe.ride.repository;

import com.liftlagbe.ride.domain.Ride;
import com.liftlagbe.ride.domain.RideStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface RideRepository extends JpaRepository<Ride, UUID> {
    List<Ride> findByPassengerIdOrderByDepartureTimeDesc(UUID passengerId);

    List<Ride> findByStatus(RideStatus status);

    boolean existsByPassengerIdAndStatusIn(UUID passengerId, Collection<RideStatus> statuses);

    boolean existsByPassengerIdAndStatus(UUID passengerId, RideStatus status);

    List<Ride> findByPassengerIdAndStatusAndIdNot(
            UUID passengerId,
            RideStatus status,
            UUID rideId
    );

    boolean existsByDriverIdAndStatusIn(UUID driverId, Collection<RideStatus> statuses);

    Optional<Ride> findFirstByPassengerIdAndStatusInOrderByDepartureTimeDesc(
            UUID passengerId,
            Collection<RideStatus> statuses
    );

    Optional<Ride> findFirstByDriverIdAndStatusInOrderByDepartureTimeDesc(
            UUID driverId,
            Collection<RideStatus> statuses
    );

    List<Ride> findByDriverIdOrderByDepartureTimeDesc(UUID driverId);

    List<Ride> findAllByOrderByDepartureTimeDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ride from Ride ride where ride.id = :id")
    Optional<Ride> findByIdForUpdate(@Param("id") UUID id);
}
