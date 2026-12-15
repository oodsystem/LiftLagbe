package com.liftlagbe.ride;

import com.liftlagbe.ride.domain.DriverAvailability;
import com.liftlagbe.ride.domain.DriverAvailabilityStatus;
import com.liftlagbe.ride.domain.Ride;
import com.liftlagbe.ride.domain.RideStatus;
import com.liftlagbe.ride.dto.ActiveSharingRequestResponse;
import com.liftlagbe.ride.dto.AcceptedSharingRideResponse;
import com.liftlagbe.ride.dto.AvailabilityRequest;
import com.liftlagbe.ride.dto.CreateRideRequest;
import com.liftlagbe.ride.dto.InitializeRideSettlementRequest;
import com.liftlagbe.ride.dto.SharingPassengerWeightResponse;
import com.liftlagbe.ride.exception.RideException;
import com.liftlagbe.ride.repository.DriverAvailabilityRepository;
import com.liftlagbe.ride.repository.RideRepository;
import com.liftlagbe.ride.service.ActiveSharingRequestClient;
import com.liftlagbe.ride.service.NotificationClient;
import com.liftlagbe.ride.service.PaymentSettlementClient;
import com.liftlagbe.ride.service.RideService;
import com.liftlagbe.ride.service.SharingHistoryClient;
import com.liftlagbe.ride.service.SharingRosterClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RideServiceTest {
    @Mock
    private RideRepository rideRepository;

    @Mock
    private DriverAvailabilityRepository availabilityRepository;

    @Mock
    private ActiveSharingRequestClient activeSharingRequestClient;

    @Mock
    private SharingHistoryClient sharingHistoryClient;

    @Mock
    private SharingRosterClient sharingRosterClient;

    @Mock
    private PaymentSettlementClient paymentSettlementClient;

    @Mock
    private NotificationClient notificationClient;

    @Test
    void availableSharingRidesOnlyReturnsSharingOpenRides() {
        Ride ride = new Ride();
        ride.setPassengerId(UUID.randomUUID());
        ride.setStatus(RideStatus.SHARING_OPEN);
        when(rideRepository.findByStatus(RideStatus.SHARING_OPEN)).thenReturn(List.of(ride));

        RideService service = service();

        assertThat(service.availableSharingRides()).hasSize(1);
        verify(rideRepository).findByStatus(RideStatus.SHARING_OPEN);
    }

    @Test
    void sharingRideStatusReturnsCurrentRideStatus() {
        UUID rideId = UUID.randomUUID();
        Ride ride = new Ride();
        ride.setStatus(RideStatus.IN_PROGRESS);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        RideService service = service();

        assertThat(service.sharingRideStatus(rideId)).isEqualTo(RideStatus.IN_PROGRESS);
    }

    @Test
    void missingAvailabilityDefaultsToInactive() {
        UUID driverId = UUID.randomUUID();
        when(availabilityRepository.findById(driverId)).thenReturn(Optional.empty());

        RideService service = service();

        assertThat(service.driverAvailability(driverId).status()).isEqualTo(DriverAvailabilityStatus.INACTIVE);
    }

    @Test
    void activeDriverCanAcceptAvailableRide() {
        UUID driverId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        DriverAvailability availability = new DriverAvailability(driverId);
        availability.setStatus(DriverAvailabilityStatus.ACTIVE);

        Ride ride = new Ride();
        ride.setPassengerId(UUID.randomUUID());
        ride.setStatus(RideStatus.REQUESTED);

        when(availabilityRepository.findByDriverIdForUpdate(driverId))
                .thenReturn(Optional.of(availability));
        when(rideRepository.findByIdForUpdate(rideId)).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RideService service = service();

        var response = service.acceptRide(driverId, rideId, "Bearer token");

        assertThat(response.status()).isEqualTo(RideStatus.ACCEPTED);
        assertThat(response.driverId()).isEqualTo(driverId);
        assertThat(availability.getStatus()).isEqualTo(DriverAvailabilityStatus.BUSY);
        verify(rideRepository).save(ride);
    }

    @Test
    void acceptingRideCancelsThePassengersOtherPendingRequests() {
        UUID driverId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        DriverAvailability availability = new DriverAvailability(driverId);
        availability.setStatus(DriverAvailabilityStatus.ACTIVE);

        Ride acceptedRide = new Ride();
        acceptedRide.setPassengerId(passengerId);
        acceptedRide.setStatus(RideStatus.REQUESTED);
        Ride otherPendingRide = new Ride();
        otherPendingRide.setPassengerId(passengerId);
        otherPendingRide.setStatus(RideStatus.REQUESTED);

        when(availabilityRepository.findByDriverIdForUpdate(driverId))
                .thenReturn(Optional.of(availability));
        when(rideRepository.findByIdForUpdate(rideId)).thenReturn(Optional.of(acceptedRide));
        when(rideRepository.save(any(Ride.class))).thenAnswer(invocation -> {
            Ride savedRide = invocation.getArgument(0);
            if (savedRide == acceptedRide) {
                ReflectionTestUtils.setField(savedRide, "id", rideId);
            }
            return savedRide;
        });
        when(rideRepository.findByPassengerIdAndStatusAndIdNot(
                passengerId,
                RideStatus.REQUESTED,
                rideId
        )).thenReturn(List.of(otherPendingRide));

        service().acceptRide(driverId, rideId, "Bearer token");

        assertThat(acceptedRide.getStatus()).isEqualTo(RideStatus.ACCEPTED);
        assertThat(otherPendingRide.getStatus()).isEqualTo(RideStatus.CANCELLED);
        verify(rideRepository).saveAll(List.of(otherPendingRide));
    }

    @Test
    void busyDriverCannotAcceptAnotherRide() {
        UUID driverId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        DriverAvailability availability = new DriverAvailability(driverId);
        availability.setStatus(DriverAvailabilityStatus.BUSY);

        when(availabilityRepository.findByDriverIdForUpdate(driverId))
                .thenReturn(Optional.of(availability));

        RideService service = service();

        assertThatThrownBy(() -> service.acceptRide(driverId, rideId, "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("ACTIVE");
    }

    @Test
    void driverWithAnActiveRideCannotAcceptAnotherEvenIfAvailabilityIsActive() {
        UUID driverId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        DriverAvailability availability = new DriverAvailability(driverId);
        availability.setStatus(DriverAvailabilityStatus.ACTIVE);
        when(availabilityRepository.findByDriverIdForUpdate(driverId)).thenReturn(Optional.of(availability));
        when(rideRepository.existsByDriverIdAndStatusIn(driverId, List.of(
                RideStatus.ACCEPTED,
                RideStatus.SHARING_OPEN,
                RideStatus.IN_PROGRESS
        ))).thenReturn(true);

        assertThatThrownBy(() -> service().acceptRide(driverId, rideId, "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("current ride");
    }

    @Test
    void busyDriverCannotManuallyChangeAvailability() {
        UUID driverId = UUID.randomUUID();
        DriverAvailability availability = new DriverAvailability(driverId);
        availability.setStatus(DriverAvailabilityStatus.BUSY);
        when(availabilityRepository.findByDriverIdForUpdate(driverId)).thenReturn(Optional.of(availability));

        RideService service = service();

        assertThatThrownBy(() -> service.updateAvailability(
                driverId,
                new AvailabilityRequest(DriverAvailabilityStatus.ACTIVE)))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("while a ride is active");
        assertThat(availability.getStatus()).isEqualTo(DriverAvailabilityStatus.BUSY);
    }

    @Test
    void rideCannotBeCompletedBeforeItStarts() {
        UUID driverId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        Ride ride = new Ride();
        ride.setPassengerId(UUID.randomUUID());
        ride.setDriverId(driverId);
        ride.setStatus(RideStatus.ACCEPTED);

        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));

        RideService service = service();

        assertThatThrownBy(() -> service.completeRide(driverId, rideId, "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("in-progress");
    }

    @Test
    void completingRideCreatesCashSettlementForPrimaryAndAcceptedSharedPassengers() {
        UUID driverId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        UUID secondaryId = UUID.randomUUID();
        Ride ride = new Ride();
        ReflectionTestUtils.setField(ride, "id", rideId);
        ride.setPassengerId(primaryId);
        ride.setDriverId(driverId);
        ride.setPickup("Pickup");
        ride.setDestination("Destination");
        ride.setDepartureTime(Instant.now());
        ride.setProposedFare(new BigDecimal("100.00"));
        ride.setStatus(RideStatus.IN_PROGRESS);
        DriverAvailability availability = new DriverAvailability(driverId);
        availability.setStatus(DriverAvailabilityStatus.BUSY);
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(ride));
        when(rideRepository.findByIdForUpdate(rideId)).thenReturn(Optional.of(ride));
        when(rideRepository.save(ride)).thenReturn(ride);
        when(availabilityRepository.findByDriverIdForUpdate(driverId)).thenReturn(Optional.of(availability));
        when(sharingRosterClient.getAcceptedPassengers(rideId, "Bearer token"))
                .thenReturn(List.of(
                        new SharingPassengerWeightResponse(primaryId, 40),
                        new SharingPassengerWeightResponse(secondaryId, 25)
                ));

        var response = service().completeRide(driverId, rideId, "Bearer token");

        assertThat(response.status()).isEqualTo(RideStatus.COMPLETED);
        assertThat(availability.getStatus()).isEqualTo(DriverAvailabilityStatus.ACTIVE);
        verify(paymentSettlementClient).initializeSettlement(
                org.mockito.ArgumentMatchers.argThat(request ->
                        request.rideId().equals(rideId)
                                && request.driverId().equals(driverId)
                                && request.passengerWeights().equals(List.of(
                                        new com.liftlagbe.ride.dto.PassengerWeightRequest(primaryId, 40),
                                        new com.liftlagbe.ride.dto.PassengerWeightRequest(secondaryId, 25)
                                ))
                ),
                eq("Bearer token")
        );
    }

    @Test
    void passengerCannotCreateRideWhileTheirOwnRideIsActive() {
        UUID passengerId = UUID.randomUUID();
        when(rideRepository.existsByPassengerIdAndStatusIn(
                passengerId,
                List.of(RideStatus.ACCEPTED, RideStatus.SHARING_OPEN, RideStatus.IN_PROGRESS)
        )).thenReturn(true);

        assertThatThrownBy(() -> service().createRide(passengerId, createRideRequest(), "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("already in an active ride");
        verifyNoInteractions(activeSharingRequestClient);
    }

    @Test
    void passengerCannotRequestAnotherRideWithUnpaidBalance() {
        UUID passengerId = UUID.randomUUID();
        when(paymentSettlementClient.hasOutstandingPassengerPayments("Bearer token")).thenReturn(true);

        assertThatThrownBy(() -> service().createRide(passengerId, createRideRequest(), "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("outstanding ride balance");
        verifyNoInteractions(activeSharingRequestClient);
    }

    @Test
    void passengerCannotCreateAnotherRideWhileARequestIsPending() {
        UUID passengerId = UUID.randomUUID();
        when(rideRepository.existsByPassengerIdAndStatus(passengerId, RideStatus.REQUESTED))
                .thenReturn(true);

        assertThatThrownBy(() -> service().createRide(passengerId, createRideRequest(), "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("pending ride request");
        verifyNoInteractions(paymentSettlementClient, activeSharingRequestClient);
    }

    @Test
    void passengerWithAcceptedSharedSeatCannotCreateRideUntilThatRideEnds() {
        UUID passengerId = UUID.randomUUID();
        UUID sharedRideId = UUID.randomUUID();
        Ride sharedRide = new Ride();
        sharedRide.setStatus(RideStatus.IN_PROGRESS);
        when(rideRepository.existsByPassengerIdAndStatusIn(
                passengerId,
                List.of(RideStatus.ACCEPTED, RideStatus.SHARING_OPEN, RideStatus.IN_PROGRESS)
        )).thenReturn(false);
        when(activeSharingRequestClient.getAcceptedRequest("Bearer token"))
                .thenReturn(Optional.of(new ActiveSharingRequestResponse(sharedRideId, "ACCEPTED")));
        when(rideRepository.findById(sharedRideId)).thenReturn(Optional.of(sharedRide));

        assertThatThrownBy(() -> service().createRide(passengerId, createRideRequest(), "Bearer token"))
                .isInstanceOf(RideException.class)
                .hasMessageContaining("already in an active ride");
    }

    @Test
    void passengerCanCreateRideAfterTheirAcceptedSharedRideEnds() {
        UUID passengerId = UUID.randomUUID();
        UUID sharedRideId = UUID.randomUUID();
        Ride sharedRide = new Ride();
        sharedRide.setStatus(RideStatus.COMPLETED);
        when(rideRepository.existsByPassengerIdAndStatusIn(
                passengerId,
                List.of(RideStatus.ACCEPTED, RideStatus.SHARING_OPEN, RideStatus.IN_PROGRESS)
        )).thenReturn(false);
        when(activeSharingRequestClient.getAcceptedRequest("Bearer token"))
                .thenReturn(Optional.of(new ActiveSharingRequestResponse(sharedRideId, "ACCEPTED")));
        when(rideRepository.findById(sharedRideId)).thenReturn(Optional.of(sharedRide));
        when(rideRepository.save(any(Ride.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service().createRide(passengerId, createRideRequest(), "Bearer token");

        assertThat(response.status()).isEqualTo(RideStatus.REQUESTED);
    }

    @Test
    void passengerCurrentRideIncludesAcceptedSharedSeatRide() {
        UUID passengerId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        Ride sharedRide = new Ride();
        sharedRide.setPassengerId(UUID.randomUUID());
        sharedRide.setStatus(RideStatus.IN_PROGRESS);
        sharedRide.setPickup("Pickup");
        sharedRide.setDestination("Destination");
        when(rideRepository.findFirstByPassengerIdAndStatusInOrderByDepartureTimeDesc(
                passengerId,
                List.of(RideStatus.ACCEPTED, RideStatus.SHARING_OPEN, RideStatus.IN_PROGRESS)
        )).thenReturn(Optional.empty());
        when(activeSharingRequestClient.getAcceptedRequest("Bearer token"))
                .thenReturn(Optional.of(new ActiveSharingRequestResponse(rideId, "ACCEPTED")));
        when(rideRepository.findById(rideId)).thenReturn(Optional.of(sharedRide));

        var currentRide = service().currentRide(passengerId, false, "Bearer token");

        assertThat(currentRide).isPresent();
        assertThat(currentRide.get().pickup()).isEqualTo("Pickup");
        assertThat(currentRide.get().status()).isEqualTo(RideStatus.IN_PROGRESS);
    }

    @Test
    void passengerHistoryIncludesAcceptedSharedRides() {
        UUID passengerId = UUID.randomUUID();
        UUID sharedRideId = UUID.randomUUID();
        Ride sharedRide = new Ride();
        ReflectionTestUtils.setField(sharedRide, "id", sharedRideId);
        sharedRide.setPassengerId(UUID.randomUUID());
        sharedRide.setPickup("Shared pickup");
        sharedRide.setDestination("Shared destination");
        sharedRide.setDepartureTime(Instant.now());
        sharedRide.setProposedFare(new BigDecimal("50.00"));
        sharedRide.setStatus(RideStatus.COMPLETED);

        when(rideRepository.findByPassengerIdOrderByDepartureTimeDesc(passengerId)).thenReturn(List.of());
        when(sharingHistoryClient.getPassengerRideHistory("Bearer token"))
                .thenReturn(List.of(new AcceptedSharingRideResponse(sharedRideId, "COMPLETED")));
        when(rideRepository.findAllById(List.of(sharedRideId))).thenReturn(List.of(sharedRide));

        var history = service().passengerHistory(passengerId, "Bearer token");

        assertThat(history).hasSize(1);
        assertThat(history.getFirst().id()).isEqualTo(sharedRideId);
        assertThat(history.getFirst().status()).isEqualTo(RideStatus.COMPLETED);
    }

    @Test
    void adminHistoryReturnsEveryRideInDepartureOrder() {
        Ride ride = new Ride();
        ride.setPassengerId(UUID.randomUUID());
        ride.setPickup("Pickup");
        ride.setDestination("Destination");
        ride.setDepartureTime(Instant.now());
        ride.setProposedFare(new BigDecimal("50.00"));
        when(rideRepository.findAllByOrderByDepartureTimeDesc()).thenReturn(List.of(ride));

        assertThat(service().adminRideHistory()).hasSize(1);
        verify(rideRepository).findAllByOrderByDepartureTimeDesc();
    }

    private RideService service() {
        return new RideService(
                rideRepository,
                availabilityRepository,
                activeSharingRequestClient,
                sharingHistoryClient,
                sharingRosterClient,
                paymentSettlementClient,
                notificationClient
        );
    }

    private CreateRideRequest createRideRequest() {
        return new CreateRideRequest(
                "Pickup",
                "Destination",
                Instant.now().plusSeconds(3600),
                new BigDecimal("10.00")
        );
    }
}
