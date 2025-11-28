package com.example.domain

import com.example.model.MockRepository
import kotlin.test.*
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import java.util.UUID

class RealtimeTest {
    
    private lateinit var mockRepository: MockRepository
    private lateinit var dbInterface: DBInterface
    private lateinit var model: Model
    
    @BeforeTest
    fun setup() = runTest {
        mockRepository = MockRepository()
        dbInterface = DBInterface(mockRepository)
        dbInterface.initialize()
        model = Model(dbInterface)
        
        // Sign up a user (this will set up the Model's user and subscribe to realtime)
        model.signUp("Test User", "test@example.com", "password")
    }
    
    @AfterTest
    fun teardown() = runTest {
        dbInterface.close()
    }
    
    @Test
    fun testSubscribeToRealtimeUpdates() = runTest {
        // Create a simple listener that tracks callbacks
        var tripUpdateReceived = false
        var receivedTrip: Trip? = null
        var receivedChangeType: ChangeType? = null
        
        val testListener = object : RealtimeListener {
            override fun onTripChanged(changeType: ChangeType, trip: Trip?) {
                tripUpdateReceived = true
                receivedTrip = trip
                receivedChangeType = changeType
            }
        }
        
        // Subscribe to realtime updates
        dbInterface.subscribeToRealtimeUpdates(testListener)
        
        // Create a trip and trigger an update
        val trip = Trip(
            name = "Test Trip",
            primaryUserId = model.user.id,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(3)
        )
        mockRepository.saveTrip(trip)
        
        // Manually trigger the realtime callback
        mockRepository.triggerTripUpdate(trip, ChangeType.INSERT)
        
        // Verify the listener was called
        assertTrue(tripUpdateReceived, "Trip update callback should have been received")
        assertNotNull(receivedTrip, "Received trip should not be null")
        assertEquals(trip.id, receivedTrip?.id, "Received trip ID should match")
        assertEquals(ChangeType.INSERT, receivedChangeType, "Change type should be INSERT")
    }
    
    @Test
    fun testRealtimeTripUpdateThroughModel() = runTest {
        // Model is already subscribed to realtime updates from setup (via signUp)
        
        // Create a trip in the repository
        val trip = Trip(
            name = "Realtime Test Trip",
            primaryUserId = model.user.id,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(5)
        )
        mockRepository.saveTrip(trip)
        
        // Track initial state
        val initialTripCount = model.trips.size
        
        // Trigger realtime update
        mockRepository.triggerTripUpdate(trip, ChangeType.INSERT)
        
        // Verify the trip was added to Model's trips map
        assertTrue(model.trips.containsKey(trip.id), "Trip should be in Model's trips map after realtime update")
        assertEquals(initialTripCount + 1, model.trips.size, "Trip count should increase by 1")
    }
    
    @Test
    fun testRealtimeTripUpdate() = runTest {
        // Model is already subscribed to realtime updates from setup (via signUp)
        
        // Create and save a trip first
        val trip = model.createTrip(
            name = "Original Trip",
            primaryUserId = model.user.id,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(2)
        )
        
        val originalEndDate = trip.endDate
        
        // Update the trip in the repository directly
        trip.updateDates(trip.startDate, trip.endDate.plusDays(3))
        mockRepository.updateTrip(trip)
        
        // Trigger realtime update callback
        mockRepository.triggerTripUpdate(trip, ChangeType.UPDATE)
        
        // Verify the Model's trip was updated
        val updatedTrip = model.getTrip(trip.id)
        assertNotNull(updatedTrip, "Trip should exist in Model")
        assertEquals(trip.endDate, updatedTrip?.endDate, "Trip end date should be updated")
        assertNotEquals(originalEndDate, updatedTrip?.endDate, "Trip end date should have changed")
    }
    
    @Test
    fun testUnsubscribeFromRealtimeUpdates() = runTest {
        var callbackReceived = false
        
        val testListener = object : RealtimeListener {
            override fun onTripChanged(changeType: ChangeType, trip: Trip?) {
                callbackReceived = true
            }
        }
        
        // Subscribe
        dbInterface.subscribeToRealtimeUpdates(testListener)
        
        // Create a trip and trigger update
        val trip = Trip(
            name = "Test Trip",
            primaryUserId = model.user.id,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(1)
        )
        mockRepository.saveTrip(trip)
        mockRepository.triggerTripUpdate(trip, ChangeType.INSERT)
        
        // Verify callback was received
        assertTrue(callbackReceived, "Callback should be received before unsubscribe")
        
        // Unsubscribe
        callbackReceived = false
        dbInterface.unsubscribeFromRealtimeUpdates()
        
        // Trigger another update
        mockRepository.triggerTripUpdate(trip, ChangeType.UPDATE)
        
        // Verify callback was NOT received after unsubscribe
        assertFalse(callbackReceived, "Callback should NOT be received after unsubscribe")
    }
}

