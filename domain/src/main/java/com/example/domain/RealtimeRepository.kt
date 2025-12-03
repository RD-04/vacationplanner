package com.example.domain

/**
 * Optional interface for repositories that support realtime updates.
 * This allows DBInterface to call realtime methods without importing model classes.
 */
interface RealtimeRepository {
    fun setRealtimeCallback(callback: RealtimeUpdateCallback)
    suspend fun subscribeToRealtime()
    suspend fun unsubscribeFromRealtime()
}

