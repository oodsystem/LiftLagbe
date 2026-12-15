package com.liftlagbe.payment.repository;

import com.liftlagbe.payment.domain.PassengerPayment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PassengerPaymentRepository extends JpaRepository<PassengerPayment, UUID> {
    List<PassengerPayment> findByRideId(UUID rideId);

    List<PassengerPayment> findByPassengerId(UUID passengerId);

    Optional<PassengerPayment> findByRideIdAndPassengerId(UUID rideId, UUID passengerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from PassengerPayment payment where payment.rideId = :rideId and payment.passengerId = :passengerId")
    Optional<PassengerPayment> findByRidePassengerForUpdate(
            @Param("rideId") UUID rideId,
            @Param("passengerId") UUID passengerId
    );
}
