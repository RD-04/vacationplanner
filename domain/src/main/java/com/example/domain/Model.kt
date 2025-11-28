package com.example.domain

import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlin.collections.get

class Model (
    dbModel: DBInterface,
) : Publisher() {
    companion object {
        // When allowing for AI features, change the comment to use the real key
        //const val OPENAPI_KEY: String = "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"

        const val OPENAPI_KEY: String = "pleaseOpenAIGiveMeAccess"
    }

    lateinit var user: User
    val events: MutableMap<UUID, Event> = mutableMapOf()
    val trips: MutableMap<UUID, Trip> = mutableMapOf()
    // lightweight map of external users (id -> email) for demo/invite purposes
    val externalUsers: MutableMap<UUID, String> = mutableMapOf()

    val dbModel = dbModel

    val isAiEnabled: Boolean
    val aiAssistant: AIAssistant?

    // Realtime listener to handle database updates
    private val realtimeListener = object : RealtimeListener {
        override fun onUserChanged(changeType: ChangeType, user: User?) {
            if (user != null && user.id == this@Model.user.id) {
                when (changeType) {
                    ChangeType.UPDATE -> {
                        this@Model.user = user
                        notifySubscribers()
                    }
                    ChangeType.DELETE -> {
                        // User was deleted - handle logout
                        GlobalScope.launch {
                            logout()
                        }
                    }
                    else -> {}
                }
            }
        }

        override fun onTripChanged(changeType: ChangeType, trip: Trip?) {
            println("Model.onTripChanged: changeType=$changeType, trip=${if (trip != null) "Trip(id=${trip.id}, name=${trip.name})" else "null"}")
            if (trip != null) {
                when (changeType) {
                    ChangeType.INSERT, ChangeType.UPDATE -> {
                        println("Model.onTripChanged: Updating trip ${trip.id} in trips map")
                        trips[trip.id] = trip
                        // Update user's trip list if this user is part of the trip
                        if (trip.users.contains(user.id) || trip.primaryUserId == user.id) {
                            println("Model.onTripChanged: User ${user.id} is part of trip ${trip.id}")
                            if (!user.trips.contains(trip)) {
                                println("Model.onTripChanged: Adding trip to user's trip list")
                                user.addTrip(trip)
                            } else {
                                // Update existing trip in user's trip list
                                val index = user.trips.indexOfFirst { it.id == trip.id }
                                if (index >= 0) {
                                    println("Model.onTripChanged: Updating trip at index $index in user's trip list")
                                    user.trips[index] = trip
                                }
                            }
                        } else {
                            println("Model.onTripChanged: User ${user.id} is NOT part of trip ${trip.id} (users=${trip.users}, primaryUserId=${trip.primaryUserId})")
                        }
                        println("Model.onTripChanged: Notifying subscribers")
                        notifySubscribers()
                    }
                    ChangeType.DELETE -> {
                        trips.remove(trip.id)
                        user.removeTrip(trip)
                        notifySubscribers()
                    }
                }
            } else {
                println("Model.onTripChanged: Trip is null, ignoring update")
            }
        }

        override fun onEventChanged(changeType: ChangeType, event: Event?) {
            if (event != null) {
                when (changeType) {
                    ChangeType.INSERT, ChangeType.UPDATE -> {
                        events[event.id] = event
                        // Update trip if event belongs to a trip we're tracking
                        trips.values.forEach { trip ->
                            if (trip.containsEvent(event.id)) {
                                notifySubscribers()
                                return
                            }
                        }
                        notifySubscribers()
                    }
                    ChangeType.DELETE -> {
                        events.remove(event.id)
                        // Remove from trip's day plans
                        trips.values.forEach { trip ->
                            trip.removeEventFromAllDays(event.id)
                        }
                        notifySubscribers()
                    }
                }
            } else if (changeType == ChangeType.DELETE) {
                // Event was deleted but we don't have the event object
                notifySubscribers()
            }
        }

        override fun onUserTripChanged(changeType: ChangeType, tripId: UUID, userId: UUID) {
            if (userId == this@Model.user.id) {
                // Launch coroutine to fetch trip asynchronously
                GlobalScope.launch {
                    val trip = dbModel.getTripById(tripId)
                    if (trip != null) {
                        when (changeType) {
                            ChangeType.INSERT -> {
                                trips[tripId] = trip
                                if (!user.trips.contains(trip)) {
                                    user.addTrip(trip)
                                }
                                notifySubscribers()
                            }
                            ChangeType.DELETE -> {
                                val removedTrip = trips.remove(tripId)
                                if (removedTrip != null) {
                                    user.removeTrip(removedTrip)
                                }
                                notifySubscribers()
                            }
                            else -> {}
                        }
                    }
                }
            }
        }

        override fun onAccommodationEventChanged(changeType: ChangeType, eventId: UUID) {
            handleEventTypeChange(changeType, eventId)
        }

        override fun onTransportEventChanged(changeType: ChangeType, eventId: UUID) {
            handleEventTypeChange(changeType, eventId)
        }

        override fun onActivityEventChanged(changeType: ChangeType, eventId: UUID) {
            handleEventTypeChange(changeType, eventId)
        }

        override fun onFoodEventChanged(changeType: ChangeType, eventId: UUID) {
            handleEventTypeChange(changeType, eventId)
        }

        override fun onActivityParticipantChanged(changeType: ChangeType, activityId: UUID, userId: UUID) {
            val event = events[activityId]
            if (event is Activity) {
                when (changeType) {
                    ChangeType.INSERT -> {
                        if (!event.participants.contains(userId)) {
                            val updatedEvent = event.copy(participants = event.participants + userId)
                            events[activityId] = updatedEvent
                            notifySubscribers()
                        }
                    }
                    ChangeType.DELETE -> {
                        if (event.participants.contains(userId)) {
                            val updatedEvent = event.copy(participants = event.participants.filter { it != userId })
                            events[activityId] = updatedEvent
                            notifySubscribers()
                        }
                    }
                    else -> {}
                }
            }
        }

        private fun handleEventTypeChange(changeType: ChangeType, eventId: UUID) {
            when (changeType) {
                ChangeType.INSERT, ChangeType.UPDATE -> {
                    // Launch coroutine to fetch event asynchronously
                    GlobalScope.launch {
                        val event = dbModel.getEventById(eventId)
                        if (event != null) {
                            events[eventId] = event
                            notifySubscribers()
                        }
                    }
                }
                ChangeType.DELETE -> {
                    events.remove(eventId)
                    trips.values.forEach { trip ->
                        trip.removeEventFromAllDays(eventId)
                    }
                    notifySubscribers()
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
        // Also populate the Model's trips map
        this.user.trips.forEach { trip ->
            trips[trip.id] = trip
        }
    }

    suspend fun initialize() {
        val tripList = dbModel.getAllTrips()

        tripList.forEach { trip ->
            trips[trip.id] = trip
        }

//        val eventList = dbModel.getAllEvents()
//
//        eventList.forEach { event ->
//            events[event.id] = event
//        }
    }

    suspend fun login(username: String, password: String): Boolean {
//        user = User(username, password)
//
//        return user.loggedIn

        println("Model.login: Starting login for username: $username")
        return try {
            val user = dbModel.signInUser(username, password)
            if (user == null) {
                println("Model.login: signInUser returned null")
                return false
            }
            println("Model.login: Got user from signInUser: ${user.id}, loggedIn=${user.loggedIn}")
            
            this.user = user
            println("Model.login: Set this.user, now calling getUserData()")
            
            getUserData()
            println("Model.login: getUserData() completed. User has ${this.user.trips.size} trips")

            // Subscribe to realtime updates after successful login
            try {
                println("Model.login: Attempting to subscribe to realtime updates")
                dbModel.subscribeToRealtimeUpdates(realtimeListener)
                println("Model.login: Successfully subscribed to realtime updates")
            } catch (e: Exception) {
                // Log error but don't fail login if realtime subscription fails
                println("Model.login: Failed to subscribe to realtime updates: ${e.message}")
                e.printStackTrace()
            }

            val result = user.loggedIn
            println("Model.login: Returning ${result}, user.loggedIn=${user.loggedIn}")
            result
        } catch (e: Exception) {
            println("Model.login: Exception occurred: ${e.message}")
            e.printStackTrace()
            false
        }

    }

    suspend fun signUp(username: String, email: String, password: String): Boolean {
        return try {
            val user = dbModel.signUpUser(username, email, password)!!
            this.user = user
            getUserData()

            // Subscribe to realtime updates after successful signup
            dbModel.subscribeToRealtimeUpdates(realtimeListener)

            return user.loggedIn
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

    suspend fun logout() {
        // Unsubscribe from realtime updates before logout
        dbModel.unsubscribeFromRealtimeUpdates()
        user.logout()
    }

    suspend fun createTrip(
        name: String = "Default Trip",
        primaryUserId: UUID = user.id,
        startDate: LocalDate = LocalDate.now(),
        endDate : LocalDate = startDate.plusDays(2),
        tripProperties: TripProperties = TripProperties()): Trip {

        val trip = Trip(name, primaryUserId, startDate = startDate, endDate = endDate, tripProperties = tripProperties)
//        trip.users.add(user.id)
        trips[trip.id] = trip

        dbModel.saveTrip(trip)

        user.addTrip(trip)
        notifySubscribers()
        return trip
    }

    suspend fun deleteTrip(tripId: UUID): Boolean {
        // TODO: do we need this>
//        val trip = trips.remove(tripId) ?: return false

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
        return trip.updateTripName(newName)
    }

    // TODO: Is it still used?
    suspend fun addUser(email: String): UUID {
        val user = dbModel.getUserByEmail(email)!!
        externalUsers[user.id] = email
        notifySubscribers()
        return user.id
    }

    fun getUserEmail(userId: UUID): String? {
        return externalUsers[userId]
    }

    suspend fun addUserToTrip(tripId: UUID, email: String): Boolean {
        // TODO: Do we need this? Why does this exist?

//        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
//        val user = dbModel.getUserByEmail(email)!!
//        trip.addUserToTrip(user.id)

        if (dbModel.addUserToTrip(tripId, email)) {
            notifySubscribers()
            return true
        }

        return false
    }

    suspend fun removeUserFromTrip(tripId: UUID, userId: UUID): Boolean {
//        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
//        val removed = trip.removeUserFromTrip(userId)

        if (dbModel.removeUserFromTrip(tripId, userId)) {
            notifySubscribers()
            return true
        }
        return false
    }

    suspend fun updateTripDates(tripId: UUID, newStart: LocalDate, newEnd: LocalDate): Boolean {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        val result = trip.updateDates(newStart, newEnd)
        // Save to database (will trigger realtime update)
        GlobalScope.launch {
            dbModel.updateTrip(trip)
        }
        notifySubscribers()
        return result
    }

    suspend fun updateTripProperties(tripId: UUID, origin: String, destination: String, budget: TripPropertyBudget, intensity: TripPropertyIntensity) {
        val trip = trips[tripId] ?: throw IllegalArgumentException("Trip with ID $tripId does not exist")
        trip.tripProperties.destination = destination
        trip.tripProperties.origin = origin
        trip.tripProperties.budget = budget
        trip.tripProperties.intensity = intensity
        // Save to database (will trigger realtime update)
        GlobalScope.launch {
            dbModel.updateTrip(trip)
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

    fun suggestAIEvent(tripId: UUID, date: LocalDate): Boolean {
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

    fun addEvent(aiSuggestion: AiSuggestion) {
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

    fun addEvent(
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
        additionalParams: Map<String, Any> = emptyMap()
    ) {
        // Validate trip ID exists
        val trip = trips[tripId]

//        val trip = dbModel.getTripById(tripId)

        if (trip == null) {
            throw IllegalArgumentException("Trip with ID $tripId does not exist")
        }
        
        // Validate event ID is not taken
        if (events.containsKey(eventId)) {
            throw IllegalArgumentException("Event with ID $eventId already exists")
        }
        
        // Validate event source
        if (eventSource !in listOf("confirmed", "suggestion", "AI-suggested")) {
            throw IllegalArgumentException("Event source must be one of: confirmed, suggestion, AI-suggested")
        }
        
        // Create event based on type
        val event = when (type.lowercase()) {
            "accommodation" -> createAccommodationEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            "transport" -> createTransportEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            "activity" -> createActivityEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            "food" -> createFoodEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            else -> throw IllegalArgumentException("Invalid event type: $type. Must be one of: accommodation, transport, activity, food")
        }
        
        // Check for conflicts with existing events in the trip
        validateEventConflicts(event, tripId)
        
        // Add event to model
        events[eventId] = event
        
        // Add event to trip
        trip.addEventToTrip(eventId, date)

        // Save event to database (will trigger realtime update)
        GlobalScope.launch {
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
                val conflictingAccommodation = tripEvents.filterIsInstance<Accommodation>()
                    .any { existing ->
                        existing.checkInDate == event.checkInDate || 
                        existing.checkOutDate == event.checkOutDate ||
                        (existing.checkInDate.isBefore(event.checkOutDate) && existing.checkOutDate.isAfter(event.checkInDate))
                    }
                
                if (conflictingAccommodation) {
                    throw IllegalArgumentException("Accommodation conflict: Only one accommodation per night allowed")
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
        
        // Delete event from database (will trigger realtime update)
        GlobalScope.launch {
            dbModel.deleteEvent(eventId)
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
        
        // Validate event source
        if (eventSource !in listOf("confirmed", "suggestion", "AI-suggested")) {
            throw IllegalArgumentException("Event source must be one of: confirmed, suggestion, AI-suggested")
        }
        
        // Create new event based on existing event type
        val modifiedEvent = when (existingEvent) {
            is Accommodation -> modifyAccommodationEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            is Transport -> modifyTransportEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            is Activity -> modifyActivityEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            is Food -> modifyFoodEvent(
                eventId, name, description, location, cost, isBooked, eventSource, additionalParams
            )
            else -> throw IllegalArgumentException("Unknown event type")
        }
        
        // Check for conflicts with other events in the trip (excluding the current event)
        validateEventConflictsForModification(modifiedEvent, tripId, eventId)
        
        // Update event in events map
        events[eventId] = modifiedEvent
        
        // Update event in database (will trigger realtime update)
        GlobalScope.launch {
            dbModel.updateEvent(modifiedEvent)
        }
        
        notifySubscribers()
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
                val conflictingAccommodation = tripEvents.filterIsInstance<Accommodation>()
                    .any { existing ->
                        existing.checkInDate == event.checkInDate || 
                        existing.checkOutDate == event.checkOutDate ||
                        (existing.checkInDate.isBefore(event.checkOutDate) && existing.checkOutDate.isAfter(event.checkInDate))
                    }
                
                if (conflictingAccommodation) {
                    throw IllegalArgumentException("Accommodation conflict: Only one accommodation per night allowed")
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