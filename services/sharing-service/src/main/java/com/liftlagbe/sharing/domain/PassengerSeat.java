package com.liftlagbe.sharing.domain;

public enum PassengerSeat {
    FRONT_PASSENGER(25),
    REAR_LEFT(25),
    REAR_MIDDLE(10),
    REAR_RIGHT(25);

    private final int baseWeight;

    PassengerSeat(int baseWeight) {
        this.baseWeight = baseWeight;
    }

    public int getBaseWeight() {
        return baseWeight;
    }

    public boolean canBePrimarySeat() {
        return this != REAR_MIDDLE;
    }
}
