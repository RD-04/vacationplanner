package com.example.domain

import java.util.UUID

/**
 * Callback interface for realtime updates.
 * Implement this to receive notifications when data changes in the database.
 */
interface RealtimeUpdateCallback {
    suspend fun onUserChanged(userId: UUID)
    suspend fun onTripChanged(tripId: UUID)
    suspend fun onUserTripChanged(tripId: UUID)
    suspend fun onEventChanged(eventId: UUID, tripId: UUID)
    suspend fun onAccommodationEventChanged(eventId: UUID, tripId: UUID)
    suspend fun onTransportEventChanged(eventId: UUID, tripId: UUID)
    suspend fun onActivityEventChanged(eventId: UUID, tripId: UUID)
    suspend fun onActivityParticipantChanged(activityId: UUID, tripId: UUID)
    suspend fun onFoodEventChanged(eventId: UUID, tripId: UUID)
}

