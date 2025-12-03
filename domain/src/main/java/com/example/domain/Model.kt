package com.example.domain

import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.collections.get

class Model (
    dbModel: DBInterface,
) : Publisher() {
    companion object {
        // When allowing for AI features, change the comment to use the real key
        const val OPENAPI_KEY: String = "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"

        // const val OPENAPI_KEY: String = "pleaseOpenAIGiveMeAccess"
    }

    lateinit var user: User
    val events: MutableMap<UUID, Event> = mutableMapOf()
    val trips: MutableMap<UUID, Trip> = mutableMapOf()
    // lightweight map of external users (id -> email) for demo/invite purposes
    val externalUsers: MutableMap<UUID, String> = mutableMapOf()

    val dbModel = dbModel

    // Scope for background work that should not block the UI (e.g. realtime subscriptions)
    private val realtimeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val isAiEnabled: Boolean
    val aiAssistant: AIAssistant?
    private var realtimeSubscribed = false
    val realtimeListener = object : RealtimeListener {
        override fun onTripChanged(changeType: ChangeType, trip: Trip?) {
            if (trip == null || !::user.isInitialized) return
            println("Model: onTripChanged change=$changeType tripId=${trip.id}")

            when (changeType) {
                ChangeType.INSERT, ChangeType.UPDATE -> {
                    trips[trip.id] = trip

                    // Keep the logged-in user's trip list in sync
                    val isMember = trip.primaryUserId == user.id || trip.users.contains(user.id)
                    val existingIndex = user.trips.indexOfFirst { it.id == trip.id }
                    if (isMember) {
                        if (existingIndex >= 0) {
                            user.trips[existingIndex] = trip
                        } else {
                            user.addTrip(trip)
                        }
                    } else if (existingIndex >= 0) {
                        // User was removed from this trip
                        user.removeTrip(trip)
                    }
                    notifySubscribers()
                }
                ChangeType.DELETE -> {
                    trips.remove(trip.id)
                    user.removeTrip(trip)
                    notifySubscribers()
                }
            }
        }

        override fun onUserTripChanged(changeType: ChangeType, tripId: UUID, userId: UUID) {
            // Only care about changes affecting the current user
            if (!::user.isInitialized || userId != user.id) return
            println("Model: onUserTripChanged change=$changeType tripId=$tripId userId=$userId")

            when (changeType) {
                ChangeType.INSERT -> {
                    // Fetch the full trip and add it
                    val trip = runBlocking { dbModel.getTripById(tripId) }
                    if (trip != null) {
                        trips[trip.id] = trip
                        if (!user.trips.any { it.id == trip.id }) {
                            user.addTrip(trip)
                        }
                        notifySubscribers()
                    }
                }
                ChangeType.DELETE -> {
                    val existing = trips[tripId]
                    if (existing != null) {
                        user.removeTrip(existing)
                        trips.remove(tripId)
                        notifySubscribers()
                    }
                }
                ChangeType.UPDATE -> {
                    // Role changes etc. – UI list doesn't change
                }
            }
        }

        override fun onEventChanged(changeType: ChangeType, event: Event?) {
            println("Model: onEventChanged called with change=$changeType eventId=${event?.id}")
            when (changeType) {
                ChangeType.INSERT, ChangeType.UPDATE -> {
                    if (event != null) {
                        events[event.id] = event
                        println("Model: stored event ${event.id}, notifying subscribers")
                        notifySubscribers()
                    }
                }
                ChangeType.DELETE -> {
                    if (event != null) {
                        events.remove(event.id)
                        trips.values.forEach { trip ->
                            trip.removeEventFromAllDays(event.id)
                        }
                        println("Model: removed event ${event.id}, notifying subscribers")
                        notifySubscribers()
                    }
                }
            }
        }
    }

    init {
        isAiEnabled = runBlocking {
            AIAssistant.verifyOpenAIKey(OPENAPI_KEY)
        }

        aiAssistant = if (isAiEnabled) {
            AIAssistant(OpenAILLMClient(OPENAPI_KEY))
        } else {
            null
        }
    }

    fun updateNameOfUser(name: String) {
        user.name = name
        notifySubscribers()
    }

    private suspend fun getUserData() {
        this.user.trips = dbModel.getTripsByUserId(this.user.id)
        // Notify any attached views that the user's trip list has changed
        notifySubscribers()
    }

    suspend fun initialize() {
        val tripList = dbModel.getAllTrips()

        tripList.forEach { trip ->
            trips[trip.id] = trip
        }

        println(trips)

        val eventList = dbModel.getAllEvents()

        eventList.forEach { event ->
            events[event.id] = event
        }
        println(eventList)
    }

    suspend fun login(username: String, password: String): Boolean {
//        user = User(username, password)
//
//        return user.loggedIn

        return try {
            val user = dbModel.signInUser(username, password) ?: return false
            this.user = user

            // 1) Fetch the user's trips inline so Home has data immediately
            getUserData()
            // 2) Start realtime subscriptions in the background (see ensureRealtimeUpdates)
            ensureRealtimeUpdates()

            println("Model: login successful for user ${user.id}")
            user.loggedIn
        } catch (e: Exception) {
            println("Model: login failed: ${e.message}")
            false
        }

    }

    suspend fun signUp(username: String, email: String, password: String): Boolean {
        return try {
            val user = dbModel.signUpUser(username, email, password) ?: return false
            this.user = user

            // 1) Fetch initial data inline so the first screen after sign-up has trips
            getUserData()
            // 2) Start realtime subscriptions in the background
            ensureRealtimeUpdates()

            println("Model: signUp successful for user ${user.id}")

            user.loggedIn
        } catch (e: Exception) {
            println("signUp Failed")
            println(e)
            false
        }
    }

    fun listUserTrips(): MutableList<Trip> {
        println("here: ${user.listTrips()}")
        return user.listTrips()
    }

    fun getTrip(id: UUID): Trip? {
        return trips[id]
    }

    fun getEvent(id: UUID): Event? {
        return events[id]
    }

    fun logout() {
        runBlocking {
            if (realtimeSubscribed) {
                dbModel.unsubscribeFromRealtimeUpdates()
                realtimeSubscribed = false
            }
        }
        user.logout()
    }

    private suspend fun ensureRealtimeUpdates() {
        if (!realtimeSubscribed) {
            // Mark as subscribed immediately to avoid duplicate launches
            realtimeSubscribed = true
            // Launch the potentially expensive subscription setup off the main thread
            realtimeScope.launch {
                try {
                    dbModel.subscribeToRealtimeUpdates(realtimeListener)
                    println("Model: subscribed to realtime updates")
                } catch (e: Exception) {
                    println("Failed to subscribe to realtime updates: ${e.message}")
                    // Allow retry on next call if this attempt failed
                    realtimeSubscribed = false
                }
            }
        }
    }

    suspend fun createTrip(
        name: String = "Default Trip",
        primaryUserId: UUID = user.id,
        startDate: LocalDate = LocalDate.now(),
        endDate : LocalDate = startDate.plusDays(2),
        tripProperties: TripProperties = TripProperties()): Trip {

        val trip = Trip(name, primaryUserId, startDate = startDate, endDate = endDate, tripProperties = tripProperties)
        trip.users.add(user.id)
        trips[trip.id] = trip

        dbModel.saveTrip(trip)

        user.addTrip(trip)
        notifySubscribers()
        return trip
    }

    suspend fun deleteTrip(tripId: UUID): Boolean {
        // TODO: do we need this>
        trips.remove(tripId) ?: false

        val trip = dbModel.getTripById(tripId)
        if (trip != null) {

            println("yipes: ${trip.id}")
            user.removeTrip(trip)

            dbModel.deleteTrip(trip.id)

            notifySubscribers()
            return trip.clearTrip()
        }

        return false
    }

    fun updateTripName(tripId: UUID, newName: String): String {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        val updated = trip.updateTripName(newName)
        try {
            runBlocking {
                dbModel.updateTrip(trip)
            }
        } catch (e: Exception) {
            // Log and continue; still update in-memory state
            println("Failed to persist trip name update: $e")
        }
        // ensure user's trip list references the updated Trip instance
        try {
            val idx = user.trips.indexOfFirst { it.id == trip.id }
            if (idx >= 0) {
                user.trips[idx] = trip
            } else {
                user.addTrip(trip)
            }
        } catch (e: Exception) {
            // ignore if user not initialized yet
        }

        notifySubscribers()
        return updated
    }

    // TODO: Is it still used?
    suspend fun addUser(email: String): UUID {
        val user = dbModel.getUserByEmail(email)!!
        externalUsers[user.id] = email
        notifySubscribers()
        return user.id
    }

    suspend fun getUserByID(userId: UUID): User? {
        return dbModel.getUserById(userId)
    }

    fun getUserEmail(userId: UUID): String? {
        return externalUsers[userId]
    }

    suspend fun addUserToTrip(tripId: UUID, email: String): Boolean {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")

        if (dbModel.addUserToTrip(tripId, email)) {
            notifySubscribers()
            val user = dbModel.getUserByEmail(email)!!
            trip.addUserToTrip(user.id)
            return true
        }

        return false
    }

    suspend fun removeUserFromTrip(tripId: UUID, userId: UUID): Boolean {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        val removed = trip.removeUserFromTrip(userId)

        if (dbModel.removeUserFromTrip(tripId, userId)) {
            notifySubscribers()
            return true
        }
        return false
    }

    fun updateTripDates(tripId: UUID, newStart: LocalDate, newEnd: LocalDate): Boolean {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        val result = trip.updateDates(newStart, newEnd)
        try {
            runBlocking {
                dbModel.updateTrip(trip)
            }
        } catch (e: Exception) {
            println("Failed to persist trip date update: $e")
        }

        try {
            val idx = user.trips.indexOfFirst { it.id == trip.id }
            if (idx >= 0) {
                user.trips[idx] = trip
            } else {
                user.addTrip(trip)
            }
        } catch (e: Exception) {
        }

        notifySubscribers()
        return result
    }

    fun updateTripProperties(tripId: UUID, origin: String, destination: String, budget: TripPropertyBudget, intensity: TripPropertyIntensity) {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        trip.tripProperties.destination = destination
        trip.tripProperties.origin = origin
        trip.tripProperties.budget = budget
        trip.tripProperties.intensity = intensity
        try {
            runBlocking {
                dbModel.updateTrip(trip)
            }
        } catch (e: Exception) {
            println("Failed to persist trip properties update: $e")
        }
        try {
            val idx = user.trips.indexOfFirst { it.id == trip.id }
            if (idx >= 0) {
                user.trips[idx] = trip
            } else {
                user.addTrip(trip)
            }
        } catch (e: Exception) {
        }

        notifySubscribers()
    }

    fun getDayEvents(trip: Trip, date: LocalDate) : List<Event> {
        val eventIds = trip.getEventIdsByDay(date)
        val eventsForDay: List<Event> = eventIds
            .mapNotNull { id -> events[id] }  // look up each Event, skip missing IDs
            .toMutableList()

        return eventsForDay
    }

    // make longer from end as temp solution. todo: extend arbitrary date modification
    fun increaseTripLength(tripId: UUID) {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        trip.updateDates(trip.startDate, trip.endDate.plusDays(1))
        notifySubscribers()
    }

    suspend fun suggestAIEvent(tripId: UUID, date: LocalDate): Boolean {
        if (!isAiEnabled) {
            return false
        }

        // Validate trip ID exists
        val trip = trips[tripId]
        if (trip == null) {
            throw IllegalArgumentException("Trip with ID $tripId does not exist")
        }

        if (!trip.dayPlans.contains(date)) {
            return false
        }

        val eventsForDay = getDayEvents(trip, date)

        try {
            addEvent(aiAssistant!!.recommendEvent(trip.tripProperties, eventsForDay, date, tripId))
        } catch (e: Exception) {
            print(e)
            return false
        }

        return true
    }

    suspend fun addEvent(aiSuggestion: AiSuggestion) {
        addEvent(
            aiSuggestion.eventId,
            aiSuggestion.tripId,
            aiSuggestion.type,
            aiSuggestion.eventSource,
            aiSuggestion.name,
            aiSuggestion.description,
            aiSuggestion.location,
            aiSuggestion.cost,
            aiSuggestion.isBooked,
            aiSuggestion.date,
            aiSuggestion.additionalParams
        )
    }

    suspend fun addEvent(
        eventId: UUID,
        tripId: UUID,
        type: String,
        eventSource: String,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean = false,
        date: LocalDate,
        additionalParams: Map<String, Any> = emptyMap(),
        aiSuggested: Boolean = false
    ) {
        // Resolve trip from in-memory map, current user's trips, or DB so we don't crash
        // when the trips cache hasn't been fully hydrated yet.
        var trip = trips[tripId]
        if (trip == null) {
            trip = if (::user.isInitialized) {
                user.trips.firstOrNull { it.id == tripId }
            } else {
                null
            }
        }
        if (trip == null) {
            trip = dbModel.getTripById(tripId)
            if (trip != null) {
                trips[tripId] = trip
            }
        }
        if (trip == null) {
            throw IllegalArgumentException("Trip with ID $tripId does not exist")
        }
        
        // Validate event ID is not taken
        if (events.containsKey(eventId)) {
            throw IllegalArgumentException("Event with ID $eventId already exists")
        }
        
        // Normalize basic string fields so domain validation doesn't crash on blanks
        val safeName = name.ifBlank { "N/A" }
        val safeDescription = description.ifBlank { "N/A" }
        val safeLocation = location.ifBlank { "N/A" }
        
        // Validate event source
        if (eventSource !in listOf("confirmed", "suggestion", "AI-suggested")) {
            throw IllegalArgumentException("Event source must be one of: confirmed, suggestion, AI-suggested")
        }
        
        // Create event based on type
        val event = when (type.lowercase()) {
            "accommodation" -> createAccommodationEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            "transport" -> createTransportEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            "activity" -> createActivityEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            "food" -> createFoodEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            else -> throw IllegalArgumentException("Invalid event type: $type. Must be one of: accommodation, transport, activity, food")
        }
        
        // Check for conflicts with existing events in the trip
        validateEventConflicts(event, tripId)

        println("TYPE: ${event::class}")
        // Add event to model
        events[eventId] = event

        // Add event to trip. For accommodations, attach the event to every day in its date range
        when (event) {
            is Accommodation -> {
                var d = event.checkInDate
                while (!d.isAfter(event.checkOutDate)) {
                    trip.addEventToTrip(eventId, d)
                    d = d.plusDays(1)
                }
            }
            else -> {
                trip.addEventToTrip(eventId, date)
            }
        }

        if (!aiSuggested){
            dbModel.saveEvent(event, trip.id)
        }

        notifySubscribers()
    }
    
    private fun createAccommodationEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Accommodation {
        val checkInDate = params["checkInDate"] as? LocalDate
        if (checkInDate == null) {
            throw IllegalArgumentException("checkInDate is required for accommodation")
        }
        
        val checkOutDate = params["checkOutDate"] as? LocalDate
        if (checkOutDate == null) {
            throw IllegalArgumentException("checkOutDate is required for accommodation")
        }
        
        val checkInTime = params["checkInTime"] as? String ?: "15:00"
        val checkOutTime = params["checkOutTime"] as? String ?: "11:00"
        
        return Accommodation(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            checkInDate = checkInDate,
            checkOutDate = checkOutDate,
            checkInTime = checkInTime,
            checkOutTime = checkOutTime
        )
    }
    
    private fun createTransportEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Transport {
        val startDateTime = params["startDateTime"] as? LocalDateTime
        if (startDateTime == null) {
            throw IllegalArgumentException("startDateTime is required for transport")
        }
        
        val endDateTime = params["endDateTime"] as? LocalDateTime
        if (endDateTime == null) {
            throw IllegalArgumentException("endDateTime is required for transport")
        }
        
        val transportType = params["transportType"] as? String
        if (transportType == null) {
            throw IllegalArgumentException("transportType is required for transport")
        }
        
        val departureLocation = params["departureLocation"] as? String
        if (departureLocation == null) {
            throw IllegalArgumentException("departureLocation is required for transport")
        }
        
        val arrivalLocation = params["arrivalLocation"] as? String
        if (arrivalLocation == null) {
            throw IllegalArgumentException("arrivalLocation is required for transport")
        }
        
        return Transport(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            transportType = transportType,
            departureLocation = departureLocation,
            arrivalLocation = arrivalLocation
        )
    }
    
    private fun createActivityEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Activity {
        val startDateTime = params["startDateTime"] as? LocalDateTime
        if (startDateTime == null) {
            throw IllegalArgumentException("startDateTime is required for activity")
        }
        
        val endDateTime = params["endDateTime"] as? LocalDateTime
        if (endDateTime == null) {
            throw IllegalArgumentException("endDateTime is required for activity")
        }
        
        val activityType = params["activityType"] as? String
        if (activityType == null) {
            throw IllegalArgumentException("activityType is required for activity")
        }
        
        val requiresBooking = params["requiresBooking"] as? Boolean ?: true
        val participants = params["participants"] as? List<UUID> ?: emptyList()
        
        return Activity(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            activityType = activityType,
            requiresBooking = requiresBooking,
            participants = participants
        )
    }
    
    private fun createFoodEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Food {
        val startDateTime = params["startDateTime"] as? LocalDateTime
        if (startDateTime == null) {
            throw IllegalArgumentException("startDateTime is required for food")
        }
        
        val endDateTime = params["endDateTime"] as? LocalDateTime
        if (endDateTime == null) {
            throw IllegalArgumentException("endDateTime is required for food")
        }
        
        val mealType = params["mealType"] as? String
        if (mealType == null) {
            throw IllegalArgumentException("mealType is required for food")
        }
        
        return Food(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            mealType = mealType
        )
    }
    
    private fun validateEventConflicts(event: Event, tripId: UUID) {
        val tripEvents = getEventsForTrip(tripId)
        
        when (event) {
            is Accommodation -> {
                // Check for accommodation conflicts (only one per night)
                // Allow back-to-back accommodations where one checks out on the same day another checks in.
                // Consider an accommodation conflict when date ranges overlap (not merely touch).
                val conflictingAccommodation = tripEvents.filterIsInstance<Accommodation>()
                    .any { existing ->
                        // No overlap if new.checkIn >= existing.checkOut OR new.checkOut <= existing.checkIn
                        val noOverlap = event.checkInDate >= existing.checkOutDate || event.checkOutDate <= existing.checkInDate
                        // Conflict exists when ranges overlap (i.e., not noOverlap)
                        !noOverlap
                    }

                if (conflictingAccommodation) {
                    throw IllegalArgumentException("Accommodation conflict: overlapping accommodation dates")
                }
            }
            
            is Transport, is Activity, is Food -> {
                // Check for time conflicts with other timed events
                val conflictingTimedEvent = tripEvents.filter { it is Transport || it is Activity || it is Food }
                    .any { existing ->
                        val existingStart = when (existing) {
                            is Transport -> existing.startDateTime
                            is Activity -> existing.startDateTime
                            is Food -> existing.startDateTime
                            else -> return@any false
                        }
                        val existingEnd = when (existing) {
                            is Transport -> existing.endDateTime
                            is Activity -> existing.endDateTime
                            is Food -> existing.endDateTime
                            else -> return@any false
                        }
                        val eventStart = when (event) {
                            is Transport -> event.startDateTime
                            is Activity -> event.startDateTime
                            is Food -> event.startDateTime
                            else -> return@any false
                        }
                        val eventEnd = when (event) {
                            is Transport -> event.endDateTime
                            is Activity -> event.endDateTime
                            is Food -> event.endDateTime
                            else -> return@any false
                        }
                        val overlap = (eventStart.isBefore(existingEnd) && eventEnd.isAfter(existingStart))
                        overlap
                    }
                
                if (conflictingTimedEvent) {
                    throw IllegalArgumentException("Time conflict: Another event is scheduled at the same time")
                }
            }
        }
    }
    
    private fun getEventsForTrip(tripId: UUID): List<Event> {
        val trip = trips[tripId] ?: return emptyList()
        return trip.getEventIds().mapNotNull { eventUuid ->
            events[eventUuid]
        }
    }

    fun deleteEvent(tripId: UUID, eventId: UUID, date: LocalDate) {
        // Validate trip exists
        val trip = trips[tripId]
        if (trip == null) {
            throw IllegalArgumentException("Trip with ID $tripId does not exist")
        }
        
        // Validate event exists
        val event = events[eventId]
        if (event == null) {
            throw IllegalArgumentException("Event with ID $eventId does not exist")
        }
        
        // Validate event belongs to trip
        if (!trip.containsEvent(eventId)) {
            throw IllegalArgumentException("Event with ID $eventId does not belong to trip $tripId")
        }
        
        // Remove event from trip
        val removedFromTrip = trip.removeEventFromTrip(eventId, date)
        if (!removedFromTrip) {
            throw IllegalArgumentException("Failed to remove event from trip")
        }
        
        // Remove event from events map
        val removedEvent = events.remove(eventId)
        if (removedEvent == null) {
            throw IllegalArgumentException("Failed to remove event from events map")
        }
        notifySubscribers()
    }
    
 
    fun modifyEvent(
        tripId: UUID,
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        additionalParams: Map<String, Any> = emptyMap()
    ) {
        // Validate trip exists
        val trip = trips[tripId]
        if (trip == null) {
            throw IllegalArgumentException("Trip with ID $tripId does not exist")
        }
        
        // Validate event exists
        val existingEvent = events[eventId]
        if (existingEvent == null) {
            throw IllegalArgumentException("Event with ID $eventId does not exist")
        }
        
        // Validate event belongs to trip
        if (!trip.containsEvent(eventId)) {
            throw IllegalArgumentException("Event with ID $eventId does not belong to trip $tripId")
        }
        
        // Normalize basic string fields so updates with blank values don't violate domain invariants
        val safeName = name.ifBlank { "N/A" }
        val safeDescription = description.ifBlank { "N/A" }
        val safeLocation = location.ifBlank { "N/A" }
        
        // Validate event source
        if (eventSource !in listOf("confirmed", "suggestion", "AI-suggested")) {
            throw IllegalArgumentException("Event source must be one of: confirmed, suggestion, AI-suggested")
        }
        
        // Create new event based on existing event type
        val modifiedEvent = when (existingEvent) {
            is Accommodation -> modifyAccommodationEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            is Transport -> modifyTransportEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            is Activity -> modifyActivityEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            is Food -> modifyFoodEvent(
                eventId, safeName, safeDescription, safeLocation, cost, isBooked, eventSource, additionalParams
            )
            else -> throw IllegalArgumentException("Unknown event type")
        }
        
        // Check for conflicts with other events in the trip (excluding the current event)
        validateEventConflictsForModification(modifiedEvent, tripId, eventId)
        
        // Update event in events map
        events[eventId] = modifiedEvent
    }
    
    private fun modifyAccommodationEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Accommodation {
        val checkInDate = params["checkInDate"] as? LocalDate
        if (checkInDate == null) {
            throw IllegalArgumentException("checkInDate is required for accommodation")
        }
        
        val checkOutDate = params["checkOutDate"] as? LocalDate
        if (checkOutDate == null) {
            throw IllegalArgumentException("checkOutDate is required for accommodation")
        }
        
        val checkInTime = params["checkInTime"] as? String ?: "15:00"
        val checkOutTime = params["checkOutTime"] as? String ?: "11:00"
        
        return Accommodation(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            checkInDate = checkInDate,
            checkOutDate = checkOutDate,
            checkInTime = checkInTime,
            checkOutTime = checkOutTime
        )
    }
    
    private fun modifyTransportEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Transport {
        val startDateTime = params["startDateTime"] as? LocalDateTime
        if (startDateTime == null) {
            throw IllegalArgumentException("startDateTime is required for transport")
        }
        
        val endDateTime = params["endDateTime"] as? LocalDateTime
        if (endDateTime == null) {
            throw IllegalArgumentException("endDateTime is required for transport")
        }
        
        val transportType = params["transportType"] as? String
        if (transportType == null) {
            throw IllegalArgumentException("transportType is required for transport")
        }
        
        val departureLocation = params["departureLocation"] as? String
        if (departureLocation == null) {
            throw IllegalArgumentException("departureLocation is required for transport")
        }
        
        val arrivalLocation = params["arrivalLocation"] as? String
        if (arrivalLocation == null) {
            throw IllegalArgumentException("arrivalLocation is required for transport")
        }
        
        return Transport(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            transportType = transportType,
            departureLocation = departureLocation,
            arrivalLocation = arrivalLocation
        )
    }
    
    private fun modifyActivityEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Activity {
        val startDateTime = params["startDateTime"] as? LocalDateTime
        if (startDateTime == null) {
            throw IllegalArgumentException("startDateTime is required for activity")
        }
        
        val endDateTime = params["endDateTime"] as? LocalDateTime
        if (endDateTime == null) {
            throw IllegalArgumentException("endDateTime is required for activity")
        }
        
        val activityType = params["activityType"] as? String
        if (activityType == null) {
            throw IllegalArgumentException("activityType is required for activity")
        }
        
        val requiresBooking = params["requiresBooking"] as? Boolean ?: true
        val participants = params["participants"] as? List<UUID> ?: emptyList()
        
        return Activity(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            activityType = activityType,
            requiresBooking = requiresBooking,
            participants = participants
        )
    }
    
    private fun modifyFoodEvent(
        eventId: UUID,
        name: String,
        description: String,
        location: String,
        cost: Double,
        isBooked: Boolean,
        eventSource: String,
        params: Map<String, Any>
    ): Food {
        val startDateTime = params["startDateTime"] as? LocalDateTime
        if (startDateTime == null) {
            throw IllegalArgumentException("startDateTime is required for food")
        }
        
        val endDateTime = params["endDateTime"] as? LocalDateTime
        if (endDateTime == null) {
            throw IllegalArgumentException("endDateTime is required for food")
        }
        
        val mealType = params["mealType"] as? String
        if (mealType == null) {
            throw IllegalArgumentException("mealType is required for food")
        }
        
        return Food(
            eventId = eventId,
            eventName = name,
            eventDescription = description,
            eventLocation = location,
            eventCost = cost,
            eventIsBooked = isBooked,
            eventSource = eventSource,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            mealType = mealType
        )
    }
    
    private fun validateEventConflictsForModification(event: Event, tripId: UUID, excludeEventId: UUID) {
        val tripEvents = getEventsForTrip(tripId).filter { it.id != excludeEventId }
        
        when (event) {
            is Accommodation -> {
                // Check for accommodation conflicts (only one per night)
                // Allow back-to-back accommodations where one checks out on the same day another checks in.
                // Conflict when date ranges overlap (not merely touch).
                val conflictingAccommodation = tripEvents.filterIsInstance<Accommodation>()
                    .any { existing ->
                        val noOverlap = event.checkInDate >= existing.checkOutDate || event.checkOutDate <= existing.checkInDate
                        !noOverlap
                    }

                if (conflictingAccommodation) {
                    throw IllegalArgumentException("Accommodation conflict: overlapping accommodation dates")
                }
            }
            
            is Transport, is Activity, is Food -> {
                // Check for time conflicts with other timed events
                val conflictingTimedEvent = tripEvents.filter { it is Transport || it is Activity || it is Food }
                    .any { existing ->
                        val existingStart = when (existing) {
                            is Transport -> existing.startDateTime
                            is Activity -> existing.startDateTime
                            is Food -> existing.startDateTime
                            else -> return@any false
                        }
                        val existingEnd = when (existing) {
                            is Transport -> existing.endDateTime
                            is Activity -> existing.endDateTime
                            is Food -> existing.endDateTime
                            else -> return@any false
                        }
                        val eventStart = when (event) {
                            is Transport -> event.startDateTime
                            is Activity -> event.startDateTime
                            is Food -> event.startDateTime
                            else -> return@any false
                        }
                        val eventEnd = when (event) {
                            is Transport -> event.endDateTime
                            is Activity -> event.endDateTime
                            is Food -> event.endDateTime
                            else -> return@any false
                        }
                        val overlap = (eventStart.isBefore(existingEnd) && eventEnd.isAfter(existingStart))
                        overlap
                    }
                
                if (conflictingTimedEvent) {
                    throw IllegalArgumentException("Time conflict: Another event is scheduled at the same time")
                }
            }
        }
    }
    
    
}