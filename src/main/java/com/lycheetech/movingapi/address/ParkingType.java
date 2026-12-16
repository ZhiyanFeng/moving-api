package com.lycheetech.movingapi.address;

/**
 * Fixed classification of where a mover's truck can park at a given
 * address, used for crew/truck sizing and pricing. Free-form specifics
 * (e.g. a 2-hour street limit, or a permit requirement) belong in the
 * accompanying parkingNotes field, not here.
 */
public enum ParkingType {
    DRIVEWAY,
    STREET,
    LOADING_DOCK
}
