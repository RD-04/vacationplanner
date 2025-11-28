package com.example.domain

import java.util.UUID


interface RealtimeListener {
    /**
     * Called when a user is inserted, updated, or deleted.
     */
    fun onUserChanged(changeType: ChangeType, user: User?) {}

    /**
     * Called when a trip is inserted, updated, or deleted.
     */
    fun onTripChanged(changeType: ChangeType, trip: Trip?) {}

    /**
     * Called when an event is inserted, updated, or deleted.
     */
    fun onEventChanged(changeType: ChangeType, event: Event?) {}

    /**
     * Called when a user_trip association is inserted or deleted.
     */
    fun onUserTripChanged(changeType: ChangeType, tripId: UUID, userId: UUID) {}

    /**
     * Called when an accommodation_event is inserted, updated, or deleted.
     */
    fun onAccommodationEventChanged(changeType: ChangeType, eventId: UUID) {}

    /**
     * Called when a transport_event is inserted, updated, or deleted.
     */
    fun onTransportEventChanged(changeType: ChangeType, eventId: UUID) {}

    /**
     * Called when an activity_event is inserted, updated, or deleted.
     */
    fun onActivityEventChanged(changeType: ChangeType, eventId: UUID) {}

    /**
     * Called when a food_event is inserted, updated, or deleted.
     */
    fun onFoodEventChanged(changeType: ChangeType, eventId: UUID) {}

    /**
     * Called when an activity_participant is inserted or deleted.
     */
    fun onActivityParticipantChanged(changeType: ChangeType, activityId: UUID, userId: UUID) {}
}

/**
 * Enum representing the type of database change.
 */
enum class ChangeType {
    INSERT,
    UPDATE,
    DELETE
}

