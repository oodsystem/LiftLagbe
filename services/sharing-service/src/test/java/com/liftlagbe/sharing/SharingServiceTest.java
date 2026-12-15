package com.liftlagbe.sharing;

import com.liftlagbe.sharing.domain.OfferedSeat;
import com.liftlagbe.sharing.domain.PassengerSeat;
import com.liftlagbe.sharing.domain.RideManifest;
import com.liftlagbe.sharing.domain.SharingRequest;
import com.liftlagbe.sharing.domain.SharingStatus;
import com.liftlagbe.sharing.dto.SharingConfigurationRequest;
import com.liftlagbe.sharing.dto.SharingDecisionRequest;
import com.liftlagbe.sharing.dto.SharingPassengerWeightResponse;
import com.liftlagbe.sharing.dto.AcceptedSharingRideResponse;
import com.liftlagbe.sharing.exception.SharingException;
import com.liftlagbe.sharing.repository.OfferedSeatRepository;
import com.liftlagbe.sharing.repository.RideManifestRepository;
import com.liftlagbe.sharing.repository.SharingRequestRepository;
import com.liftlagbe.sharing.service.RideLifecycleStatus;
import com.liftlagbe.sharing.service.RideStatusClient;
import com.liftlagbe.sharing.service.PassengerPaymentClient;
import com.liftlagbe.sharing.service.SharingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SharingServiceTest {
    @Mock
    private RideManifestRepository manifestRepository;

    @Mock
    private OfferedSeatRepository offeredSeatRepository;

    @Mock
    private SharingRequestRepository sharingRequestRepository;

    @Mock
    private RideStatusClient rideStatusClient;

    @Mock
    private PassengerPaymentClient passengerPaymentClient;

    @Test
    void rearMiddleCannotBePrimarySeat() {
        SharingService service =
                new SharingService(
                        manifestRepository,
                        offeredSeatRepository,
                        sharingRequestRepository,
                        rideStatusClient,
                        passengerPaymentClient);

        assertThatThrownBy(() -> service.selectPrimarySeat(
                UUID.randomUUID(),
                UUID.randomUUID(),
                PassengerSeat.REAR_MIDDLE
        ))
                .isInstanceOf(SharingException.class)
                .hasMessageContaining("Rear-middle");
    }

    @Test
    void rearMiddleCannotBeTheOnlyOfferedSeat() {
        UUID rideId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        RideManifest manifest = new RideManifest(rideId, primaryId);
        manifest.setPrimarySeat(PassengerSeat.FRONT_PASSENGER);

        when(manifestRepository.findByRideIdForUpdate(rideId)).thenReturn(Optional.of(manifest));

        SharingService service =
                new SharingService(
                        manifestRepository,
                        offeredSeatRepository,
                        sharingRequestRepository,
                        rideStatusClient,
                        passengerPaymentClient);

        SharingConfigurationRequest request = new SharingConfigurationRequest(
                true,
                EnumSet.of(PassengerSeat.REAR_MIDDLE)
        );

        assertThatThrownBy(() -> service.configureSharing(rideId, primaryId, request))
                .isInstanceOf(SharingException.class)
                .hasMessageContaining("only offered");
    }

    @Test
    void primaryPassengerCannotJoinOwnRide() {
        UUID rideId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        RideManifest manifest = new RideManifest(rideId, primaryId);
        manifest.setPrimarySeat(PassengerSeat.FRONT_PASSENGER);
        manifest.setSharingEnabled(true);

        when(manifestRepository.findByRideIdForUpdate(rideId)).thenReturn(Optional.of(manifest));

        SharingService service =
                new SharingService(
                        manifestRepository,
                        offeredSeatRepository,
                        sharingRequestRepository,
                        rideStatusClient,
                        passengerPaymentClient);

        assertThatThrownBy(() -> service.createSharingRequest(
                rideId,
                primaryId,
                new com.liftlagbe.sharing.dto.SharingRequestRecord(PassengerSeat.REAR_LEFT),
                "Bearer token"
        ))
                .isInstanceOf(SharingException.class)
                .hasMessageContaining("own ride");
    }

    @Test
    void passengerWithOutstandingCashBalanceCannotRequestSharedRide() {
        UUID rideId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        RideManifest manifest = openManifest(rideId, UUID.randomUUID());
        when(manifestRepository.findByRideIdForUpdate(rideId)).thenReturn(Optional.of(manifest));
        when(passengerPaymentClient.hasOutstandingPayments("Bearer token")).thenReturn(true);

        SharingService service = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient);

        assertThatThrownBy(() -> service.createSharingRequest(
                rideId,
                passengerId,
                new com.liftlagbe.sharing.dto.SharingRequestRecord(PassengerSeat.REAR_LEFT),
                "Bearer token"
        ))
                .isInstanceOf(SharingException.class)
                .hasMessageContaining("outstanding ride balance");
        verifyNoInteractions(rideStatusClient);
    }

    @Test
    void acceptedSeatRequestBlocksAnotherUntilRideEnds() {
        UUID passengerId = UUID.randomUUID();
        UUID currentRideId = UUID.randomUUID();
        UUID existingRideId = UUID.randomUUID();
        RideManifest manifest = openManifest(currentRideId, UUID.randomUUID());
        SharingRequest existingRequest = new SharingRequest(
                existingRideId,
                passengerId,
                PassengerSeat.REAR_LEFT
        );
        existingRequest.setStatus(SharingStatus.ACCEPTED);
        when(manifestRepository.findByRideIdForUpdate(currentRideId)).thenReturn(Optional.of(manifest));
        when(passengerPaymentClient.hasOutstandingPayments("Bearer token")).thenReturn(false);
        when(rideStatusClient.getStatus(currentRideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.SHARING_OPEN);
        when(sharingRequestRepository.findByRideIdAndPassengerId(currentRideId, passengerId))
                .thenReturn(Optional.empty());
        when(sharingRequestRepository.findByPassengerIdAndStatusIn(
                eq(passengerId),
                eq(List.of(SharingStatus.PENDING, SharingStatus.ACCEPTED))
        )).thenReturn(List.of(existingRequest));
        when(rideStatusClient.getStatus(existingRideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.IN_PROGRESS);

        SharingService service = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient);

        assertThatThrownBy(() -> service.createSharingRequest(
                currentRideId,
                passengerId,
                new com.liftlagbe.sharing.dto.SharingRequestRecord(PassengerSeat.REAR_RIGHT),
                "Bearer token"
        ))
                .isInstanceOf(SharingException.class)
                .hasMessageContaining("already has a pending or accepted");
    }

    @Test
    void completedRideReleasesPassengerForAnotherSharingRequest() {
        UUID passengerId = UUID.randomUUID();
        UUID currentRideId = UUID.randomUUID();
        UUID completedRideId = UUID.randomUUID();
        RideManifest manifest = openManifest(currentRideId, UUID.randomUUID());
        SharingRequest previousRequest = new SharingRequest(
                completedRideId,
                passengerId,
                PassengerSeat.REAR_LEFT
        );
        previousRequest.setStatus(SharingStatus.ACCEPTED);
        when(manifestRepository.findByRideIdForUpdate(currentRideId)).thenReturn(Optional.of(manifest));
        when(passengerPaymentClient.hasOutstandingPayments("Bearer token")).thenReturn(false);
        when(rideStatusClient.getStatus(currentRideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.SHARING_OPEN);
        when(sharingRequestRepository.findByRideIdAndPassengerId(currentRideId, passengerId))
                .thenReturn(Optional.empty());
        when(sharingRequestRepository.findByPassengerIdAndStatusIn(
                eq(passengerId),
                eq(List.of(SharingStatus.PENDING, SharingStatus.ACCEPTED))
        )).thenReturn(List.of(previousRequest), List.of());
        when(rideStatusClient.getStatus(completedRideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.COMPLETED);
        when(offeredSeatRepository.existsById(any(OfferedSeat.OfferedSeatId.class))).thenReturn(true);
        when(sharingRequestRepository.save(any(SharingRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, SharingRequest.class));

        SharingService service = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient);

        var response = service.createSharingRequest(
                currentRideId,
                passengerId,
                new com.liftlagbe.sharing.dto.SharingRequestRecord(PassengerSeat.REAR_RIGHT),
                "Bearer token"
        );

        assertThat(response.status()).isEqualTo(SharingStatus.PENDING);
        assertThat(previousRequest.getStatus()).isEqualTo(SharingStatus.COMPLETED);
    }

    @Test
    void passengerCanReadAcceptedStatusWhileRideIsInProgress() {
        UUID passengerId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        SharingRequest acceptedRequest = new SharingRequest(
                rideId,
                passengerId,
                PassengerSeat.REAR_LEFT
        );
        acceptedRequest.setStatus(SharingStatus.ACCEPTED);
        when(sharingRequestRepository.findByRideIdAndPassengerId(rideId, passengerId))
                .thenReturn(Optional.of(acceptedRequest));
        when(rideStatusClient.getStatus(rideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.IN_PROGRESS);

        SharingService service = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient);

        var response = service.getPassengerRequest(rideId, passengerId, "Bearer token");

        assertThat(response).isPresent();
        assertThat(response.orElseThrow().status()).isEqualTo(SharingStatus.ACCEPTED);
    }

    @Test
    void cancelledRideDoesNotAppearAsCompletedSharingRequest() {
        UUID passengerId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        SharingRequest acceptedRequest = new SharingRequest(
                rideId,
                passengerId,
                PassengerSeat.REAR_LEFT
        );
        acceptedRequest.setStatus(SharingStatus.ACCEPTED);
        when(sharingRequestRepository.findByRideIdAndPassengerId(rideId, passengerId))
                .thenReturn(Optional.of(acceptedRequest));
        when(rideStatusClient.getStatus(rideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.CANCELLED);
        when(sharingRequestRepository.save(acceptedRequest)).thenReturn(acceptedRequest);

        var response = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient
        ).getPassengerRequest(rideId, passengerId, "Bearer token");

        assertThat(response).isPresent();
        assertThat(response.orElseThrow().status()).isEqualTo(SharingStatus.CANCELLED);
    }

    @Test
    void pendingRequestOnCompletedRideIsCancelledNotMarkedAsTaken() {
        UUID passengerId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        SharingRequest pendingRequest = new SharingRequest(
                rideId,
                passengerId,
                PassengerSeat.REAR_LEFT
        );
        when(sharingRequestRepository.findByRideIdAndPassengerId(rideId, passengerId))
                .thenReturn(Optional.of(pendingRequest));
        when(rideStatusClient.getStatus(rideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.COMPLETED);
        when(sharingRequestRepository.save(pendingRequest)).thenReturn(pendingRequest);

        var response = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient
        ).getPassengerRequest(rideId, passengerId, "Bearer token");

        assertThat(response).isPresent();
        assertThat(response.orElseThrow().status()).isEqualTo(SharingStatus.CANCELLED);
    }

    @Test
    void settlementRosterIncludesPrimaryAndOnlyAcceptedSharingPassengers() {
        UUID rideId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        UUID acceptedId = UUID.randomUUID();
        UUID pendingId = UUID.randomUUID();
        RideManifest manifest = openManifest(rideId, primaryId);
        SharingRequest accepted = new SharingRequest(rideId, acceptedId, PassengerSeat.REAR_LEFT);
        accepted.setStatus(SharingStatus.ACCEPTED);
        SharingRequest pending = new SharingRequest(rideId, pendingId, PassengerSeat.REAR_RIGHT);

        when(manifestRepository.findById(rideId)).thenReturn(Optional.of(manifest));
        when(sharingRequestRepository.findByRideId(rideId)).thenReturn(List.of(accepted, pending));

        SharingService service = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient
        );

        assertThat(service.getAcceptedRidePassengers(rideId, "Bearer driver"))
                .containsExactly(
                        new SharingPassengerWeightResponse(primaryId, 25),
                        new SharingPassengerWeightResponse(acceptedId, 25)
                );
    }

    @Test
    void passengerHistoryIncludesAcceptedAndCompletedSharingRequests() {
        UUID passengerId = UUID.randomUUID();
        UUID acceptedRideId = UUID.randomUUID();
        UUID completedRideId = UUID.randomUUID();
        SharingRequest accepted = new SharingRequest(
                acceptedRideId,
                passengerId,
                PassengerSeat.REAR_LEFT
        );
        accepted.setStatus(SharingStatus.ACCEPTED);
        SharingRequest completed = new SharingRequest(
                completedRideId,
                passengerId,
                PassengerSeat.REAR_RIGHT
        );
        completed.setStatus(SharingStatus.COMPLETED);
        when(sharingRequestRepository.findByPassengerIdAndStatusIn(
                passengerId,
                List.of(SharingStatus.ACCEPTED, SharingStatus.COMPLETED)
        )).thenReturn(List.of(accepted, completed));

        var history = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient
        ).getPassengerRideHistory(passengerId);

        assertThat(history.stream().map(AcceptedSharingRideResponse::rideId).toList())
                .containsExactly(acceptedRideId, completedRideId);
    }

    @Test
    void seatRequestCannotBeAcceptedAfterRideStarts() {
        UUID rideId = UUID.randomUUID();
        UUID primaryId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        RideManifest manifest = openManifest(rideId, primaryId);
        SharingRequest request = new SharingRequest(rideId, UUID.randomUUID(), PassengerSeat.REAR_LEFT);
        when(manifestRepository.findByRideIdForUpdate(rideId)).thenReturn(Optional.of(manifest));
        when(sharingRequestRepository.findById(requestId)).thenReturn(Optional.of(request));
        when(rideStatusClient.getStatus(rideId, "Bearer token"))
                .thenReturn(RideLifecycleStatus.IN_PROGRESS);

        SharingService service = new SharingService(
                manifestRepository,
                offeredSeatRepository,
                sharingRequestRepository,
                rideStatusClient,
                passengerPaymentClient
        );

        assertThatThrownBy(() -> service.decideSharingRequest(
                rideId,
                primaryId,
                requestId,
                new SharingDecisionRequest(SharingStatus.ACCEPTED),
                "Bearer token"
        ))
                .isInstanceOf(SharingException.class)
                .hasMessageContaining("after the ride starts");
    }

    private RideManifest openManifest(UUID rideId, UUID primaryId) {
        RideManifest manifest = new RideManifest(rideId, primaryId);
        manifest.setPrimarySeat(PassengerSeat.FRONT_PASSENGER);
        manifest.setSharingEnabled(true);
        return manifest;
    }
}
