package com.example.domain

import java.util.UUID

interface RealtimeListener {
    fun onUserChanged(changeType: ChangeType, user: User?) {}
    fun onTripChanged(changeType: ChangeType, trip: Trip?) {}
    fun onEventChanged(changeType: ChangeType, event: Event?) {}
    fun onUserTripChanged(changeType: ChangeType, tripId: UUID, userId: UUID) {}
    fun onAccommodationEventChanged(changeType: ChangeType, eventId: UUID) {}
    fun onTransportEventChanged(changeType: ChangeType, eventId: UUID) {}
    fun onActivityEventChanged(changeType: ChangeType, eventId: UUID) {}
    fun onFoodEventChanged(changeType: ChangeType, eventId: UUID) {}
    fun onActivityParticipantChanged(changeType: ChangeType, activityId: UUID, userId: UUID) {}
}

enum class ChangeType {
    INSERT,
    UPDATE,
    DELETE
}

