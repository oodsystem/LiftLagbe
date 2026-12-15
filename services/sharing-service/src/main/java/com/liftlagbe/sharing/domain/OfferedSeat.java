package com.liftlagbe.sharing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "offered_seats")
@IdClass(OfferedSeat.OfferedSeatId.class)
public class OfferedSeat {
    @Id
    @Column(name = "ride_id")
    private UUID rideId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "seat")
    private PassengerSeat seat;

    protected OfferedSeat() {
    }

    public OfferedSeat(UUID rideId, PassengerSeat seat) {
        this.rideId = rideId;
        this.seat = seat;
    }

    public UUID getRideId() {
        return rideId;
    }

    public PassengerSeat getSeat() {
        return seat;
    }

    public static class OfferedSeatId implements Serializable {
        private UUID rideId;
        private PassengerSeat seat;

        protected OfferedSeatId() {
        }

        public OfferedSeatId(UUID rideId, PassengerSeat seat) {
            this.rideId = rideId;
            this.seat = seat;
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) {
                return true;
            }
            if (!(object instanceof OfferedSeatId that)) {
                return false;
            }
            return Objects.equals(rideId, that.rideId) && seat == that.seat;
        }

        @Override
        public int hashCode() {
            return Objects.hash(rideId, seat);
        }
    }
}
