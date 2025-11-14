package com.example.domain

import com.example.model.MockRepository
import kotlin.test.*
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class DBInterfaceTest {
    
    private lateinit var mockRepository: MockRepository
    private lateinit var dbInterface: DBInterface
    
    @BeforeTest
    fun setup() {
        mockRepository = MockRepository()
        dbInterface = DBInterface(mockRepository)
    }
    
    @AfterTest
    fun teardown() = runTest {
        dbInterface.close()
    }
    
    // ==================== CONNECTION MANAGEMENT TESTS ====================
    
    @Test
    fun testInitialize() = runTest {
        assertTrue(dbInterface.initialize())
    }
    
    @Test
    fun testClose() = runTest {
        dbInterface.initialize()
        dbInterface.close()
        // Should not throw
    }
    
    // ==================== USER OPERATIONS TESTS ====================
    
    @Test
    fun testGetUserById() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val user = User(userId, "Test User", "test@example.com")
        // Setup: save user through DBInterface
        dbInterface.saveUser(user)
        
        // Test: get user through DBInterface
        val retrieved = dbInterface.getUserById(user.id)
        assertNotNull(retrieved)
        assertEquals("Test User", retrieved?.name)
        assertEquals(user.id, retrieved?.id)
    }
    
    @Test
    fun testSaveUser() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val user = User(userId, "New User", "test@example.com")
        
        // Test: save through DBInterface
        assertTrue(dbInterface.saveUser(user))
        
        // Verify: retrieve through DBInterface
        val retrieved = dbInterface.getUserById(user.id)
        assertNotNull(retrieved)
        assertEquals("New User", retrieved?.name)
    }
    
    @Test
    fun testUpdateUser() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val user = User(userId, "Original Name", "test@example.com")
        // Setup: save through DBInterface
        dbInterface.saveUser(user)
        
        // Test: update through DBInterface
        user.name = "Updated Name"
        assertTrue(dbInterface.updateUser(user))
        
        // Verify: retrieve through DBInterface
        val updated = dbInterface.getUserById(user.id)
        assertNotNull(updated)
        assertEquals("Updated Name", updated?.name)
    }
    
    @Test
    fun testDeleteUser() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val user = User(userId, "User to Delete", "test@example.com")
        // Setup: save through DBInterface
        dbInterface.saveUser(user)
        
        // Test: delete through DBInterface
        assertTrue(dbInterface.deleteUser(user.id))
        
        // Verify: retrieve through DBInterface should return null
        val deleted = dbInterface.getUserById(user.id)
        assertNull(deleted)
    }
    
    @Test
    fun testGetUserByEmail() = runTest {
        dbInterface.initialize()
        val name = "Test User"
        val email = "test@example.com"
        val password = "password123"
        
        // Setup: sign up through DBInterface
        val signedUpUser = dbInterface.signUpUser(name, email, password)
        assertNotNull(signedUpUser)
        
        // Test: get user by email through DBInterface
        val retrieved = dbInterface.getUserByEmail(email)
        assertNotNull(retrieved)
        assertEquals(email, retrieved?.email)
    }
    
    @Test
    fun testSignUpUser() = runTest {
        dbInterface.initialize()
        val name = "New User"
        val email = "newuser@example.com"
        val password = "password123"
        
        // Test: sign up through DBInterface
        val user = dbInterface.signUpUser(name, email, password)
        assertNotNull(user)
        
        // Verify: can retrieve through DBInterface
        val retrieved = dbInterface.getUserByEmail(email)
        assertNotNull(retrieved)
    }
    
    @Test
    fun testSignInUser() = runTest {
        dbInterface.initialize()
        val name = "Test User"
        val email = "test@example.com"
        val password = "password123"
        
        // Setup: sign up through DBInterface
        dbInterface.signUpUser(name, email, password)
        
        // Test: sign in through DBInterface
        val user = dbInterface.signInUser(email, password)
        assertNotNull(user)
    }
    
    // ==================== TRIP OPERATIONS TESTS ====================
    
    @Test
    fun testGetTripById() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val trip = Trip(
            name = "Test Trip",
            primaryUserId = userId,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(7)
        )
        // Setup: save through DBInterface
        dbInterface.saveTrip(trip)
        
        // Test: get through DBInterface
        val retrieved = dbInterface.getTripById(trip.id)
        assertNotNull(retrieved)
        assertEquals("Test Trip", retrieved?.name)
        assertEquals(trip.id, retrieved?.id)
    }
    
    @Test
    fun testGetTripsByUserId() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        
        val trip1 = Trip(
            name = "Trip 1",
            primaryUserId = userId,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(3)
        )
        val trip2 = Trip(
            name = "Trip 2",
            primaryUserId = userId,
            startDate = LocalDate.now().plusDays(10),
            endDate = LocalDate.now().plusDays(15)
        )
        
        // Setup: save through DBInterface
        dbInterface.saveTrip(trip1)
        dbInterface.saveTrip(trip2)
        
        // Test: get trips through DBInterface
        val trips = dbInterface.getTripsByUserId(userId)
        assertEquals(2, trips.size)
    }
    
    @Test
    fun testSaveTrip() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val trip = Trip(
            name = "New Trip",
            primaryUserId = userId,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(7)
        )
        
        // Test: save through DBInterface
        assertTrue(dbInterface.saveTrip(trip))
        
        // Verify: retrieve through DBInterface
        val retrieved = dbInterface.getTripById(trip.id)
        assertNotNull(retrieved)
        assertEquals("New Trip", retrieved?.name)
    }
    
    @Test
    fun testUpdateTrip() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val trip = Trip(
            name = "Original Trip",
            primaryUserId = userId,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(7)
        )
        // Setup: save through DBInterface
        dbInterface.saveTrip(trip)
        
        // Test: update through DBInterface
        trip.name = "Updated Trip"
        assertTrue(dbInterface.updateTrip(trip))
        
        // Verify: retrieve through DBInterface
        val updated = dbInterface.getTripById(trip.id)
        assertNotNull(updated)
        assertEquals("Updated Trip", updated?.name)
    }
    
    @Test
    fun testDeleteTrip() = runTest {
        dbInterface.initialize()
        val userId = UUID.randomUUID()
        val trip = Trip(
            name = "Trip to Delete",
            primaryUserId = userId,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusDays(7)
        )
        // Setup: save through DBInterface
        dbInterface.saveTrip(trip)
        
        // Test: delete through DBInterface
        assertTrue(dbInterface.deleteTrip(trip.id))
        
        // Verify: retrieve through DBInterface should return null
        val deleted = dbInterface.getTripById(trip.id)
        assertNull(deleted)
    }
    
    // ==================== EVENT OPERATIONS TESTS ====================
    
    @Test
    fun testGetEventById() = runTest {
        dbInterface.initialize()
        val tripId = UUID.randomUUID()
        val eventId = UUID.randomUUID()
        
        val accommodation = Accommodation(
            eventId = eventId,
            eventName = "Hotel Stay",
            eventDescription = "Nice hotel",
            eventLocation = "Paris",
            eventCost = 150.0,
            checkInDate = LocalDate.now(),
            checkOutDate = LocalDate.now().plusDays(1),
            eventSource = "confirmed"
        )
        // Setup: save through DBInterface
        dbInterface.saveEvent(accommodation, tripId)
        
        // Test: get through DBInterface
        val retrieved = dbInterface.getEventById(eventId)
        assertNotNull(retrieved)
        assertEquals("Hotel Stay", retrieved?.name)
    }
    
    @Test
    fun testGetEventsByTripId() = runTest {
        dbInterface.initialize()
        val tripId = UUID.randomUUID()
        
        val event1 = Accommodation(
            eventId = UUID.randomUUID(),
            eventName = "Hotel",
            eventDescription = "Hotel",
            eventLocation = "Paris",
            eventCost = 150.0,
            checkInDate = LocalDate.now(),
            checkOutDate = LocalDate.now().plusDays(1),
            eventSource = "confirmed"
        )
        
        val event2 = Transport(
            eventId = UUID.randomUUID(),
            eventName = "Flight",
            eventDescription = "Flight",
            eventLocation = "Airport",
            eventCost = 500.0,
            startDateTime = LocalDateTime.now(),
            endDateTime = LocalDateTime.now().plusHours(8),
            transportType = "Flight",
            departureLocation = "NYC",
            arrivalLocation = "Paris",
            eventSource = "confirmed"
        )
        
        // Setup: save through DBInterface
        dbInterface.saveEvent(event1, tripId)
        dbInterface.saveEvent(event2, tripId)
        
        // Test: get events through DBInterface
        val events = dbInterface.getEventsByTripId(tripId)
        assertEquals(2, events.size)
    }
    
    @Test
    fun testSaveEvent() = runTest {
        dbInterface.initialize()
        val tripId = UUID.randomUUID()
        val eventId = UUID.randomUUID()
        
        val transport = Transport(
            eventId = eventId,
            eventName = "Flight to Paris",
            eventDescription = "Direct flight",
            eventLocation = "Airport",
            eventCost = 500.0,
            startDateTime = LocalDateTime.now().plusDays(1),
            endDateTime = LocalDateTime.now().plusDays(1).plusHours(8),
            transportType = "Flight",
            departureLocation = "New York",
            arrivalLocation = "Paris",
            eventSource = "confirmed"
        )
        
        // Test: save through DBInterface
        assertTrue(dbInterface.saveEvent(transport, tripId))
        
        // Verify: retrieve through DBInterface
        val retrieved = dbInterface.getEventById(eventId)
        assertNotNull(retrieved)
        assertEquals("Flight to Paris", retrieved?.name)
    }
    
    @Test
    fun testUpdateEvent() = runTest {
        dbInterface.initialize()
        val tripId = UUID.randomUUID()
        val eventId = UUID.randomUUID()
        
        val activity = Activity(
            eventId = eventId,
            eventName = "Original Activity",
            eventDescription = "Activity",
            eventLocation = "Location",
            eventCost = 25.0,
            startDateTime = LocalDateTime.now().plusDays(2),
            endDateTime = LocalDateTime.now().plusDays(2).plusHours(3),
            activityType = "Sightseeing",
            requiresBooking = true,
            participants = emptyList(),
            eventSource = "confirmed"
        )
        // Setup: save through DBInterface
        dbInterface.saveEvent(activity, tripId)
        
        // Note: Activity is a data class, so we create a new instance with updated values
        val updatedActivity = Activity(
            eventId = eventId,
            eventName = "Updated Activity",
            eventDescription = activity.eventDescription,
            eventLocation = activity.eventLocation,
            eventCost = activity.eventCost,
            startDateTime = activity.startDateTime,
            endDateTime = activity.endDateTime,
            activityType = activity.activityType,
            requiresBooking = activity.requiresBooking,
            participants = activity.participants,
            eventSource = activity.eventSource
        )
        
        // Test: update through DBInterface
        assertTrue(dbInterface.updateEvent(updatedActivity))
        
        // Verify: retrieve through DBInterface
        val retrieved = dbInterface.getEventById(eventId)
        assertNotNull(retrieved)
        assertEquals("Updated Activity", retrieved?.name)
    }
    
    @Test
    fun testDeleteEvent() = runTest {
        dbInterface.initialize()
        val tripId = UUID.randomUUID()
        val eventId = UUID.randomUUID()
        
        val food = Food(
            eventId = eventId,
            eventName = "Dinner",
            eventDescription = "Fine dining",
            eventLocation = "Restaurant",
            eventCost = 80.0,
            startDateTime = LocalDate.now().plusDays(2).atTime(19, 0),
            endDateTime = LocalDate.now().plusDays(2).atTime(21, 0),
            mealType = "Dinner",
            eventSource = "confirmed"
        )
        // Setup: save through DBInterface
        dbInterface.saveEvent(food, tripId)
        
        // Test: delete through DBInterface
        assertTrue(dbInterface.deleteEvent(eventId))
        
        // Verify: retrieve through DBInterface should return null
        val deleted = dbInterface.getEventById(eventId)
        assertNull(deleted)
    }
}

