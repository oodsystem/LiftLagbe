package com.liftlagbe.sharing.service;

public enum RideLifecycleStatus {
    REQUESTED,
    ACCEPTED,
    SHARING_OPEN,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    REJECTED;

    public boolean hasEnded() {
        return this == COMPLETED || this == CANCELLED || this == REJECTED;
    }
}
