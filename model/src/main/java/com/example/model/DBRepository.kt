package com.example.model

import com.example.domain.*
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonElement
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

// Helper imports for Realtime changes
import io.github.jan.supabase.realtime.PostgresAction

/**
 * Supabase PostgreSQL repository implementation.
 */
class DBRepository(
    private val supabaseUrl: String,
    private val supabaseAnonKey: String
) : Repository {

    private lateinit var supabase: SupabaseClient
    private var isInitialized = false
    private var realtimeListener: RealtimeListener? = null
    private val subscriptionChannels = mutableListOf<RealtimeChannel>()

    override suspend fun initialize(): Boolean {
        try {
            supabase = createSupabaseClient(
                supabaseUrl = supabaseUrl,
                supabaseKey = supabaseAnonKey
            ) {
                install(Postgrest)
                install(Auth)
                install(Realtime)
            }

            isInitialized = true
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    override suspend fun close() {
        unsubscribeFromRealtimeUpdates()
        isInitialized = false
    }

    override suspend fun getAllTrips() : MutableList<Trip>{
        requireInitialized()

        val tripList = supabase.from("trip").select().decodeList<TripDTO>()
        val trips = tripList.map { tripDTO ->

            val eventList = supabase.from("event").select(){
                filter {
                    isIn("trip_id", listOf(tripDTO.trip_id))
                }
            }.decodeList<EventDTO>()

            val userTripList = supabase.from("user_trip").select(){
                filter {
                    isIn("trip_id", listOf(tripDTO.trip_id))
                }
            }.decodeList<UserTripDTO>()

            mapTripDTOToDomain(tripDTO, userTripList, eventList)
        }

        return trips as MutableList<Trip>
    }

    override suspend fun getAllEvents() : MutableList<Event> {
        val eventList = supabase.from("event").select().decodeList<EventDTO>()
        println("events: ${eventList}")
        val events = eventList.map { eventDTO ->
            mapEventDTOToDomain(eventDTO)
        }

        return events as MutableList<Event>
    }

    // ==================== USER OPERATIONS ====================

    override suspend fun getUserByEmail(email: String): User? {
        requireInitialized()
        println(email)
        return try {
            val dto = supabase.from("user").select() {
                filter {
                    isIn("email", listOf(email))
                }
            }.decodeSingle<UserDTO>()

            println(dto)
            mapUserDTOToDomain(dto)
        } catch (e: Exception) {
            println(e)
            null
        }
    }

    override suspend fun signUpUser(username: String, email: String, password: String): User? {
        requireInitialized()
        return try {
            val userInfo = supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }

            var user = User(username, email)
            saveUser(user)

            user.loggedIn = true
            user
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun signInUser(email: String, password: String): User? {
        requireInitialized()

        return try {
            println("DBRepository.signInUser: Attempting to sign in with email: $email")
            val userInfo = supabase.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            println("DBRepository.signInUser: Auth sign in successful")

            val user = getUserByEmail(email)
            if (user == null) {
                println("DBRepository.signInUser: getUserByEmail returned null!")
                return null
            }
            println("DBRepository.signInUser: Got user: ${user.id}, ${user.name}, ${user.email}")
            user.loggedIn = true
            println("DBRepository.signInUser: Returning user with loggedIn=${user.loggedIn}")
            user
        } catch (e: Exception) {
            println("DBRepository.signInUser: Exception occurred: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    override suspend fun getUserById(userId: UUID): User? {
        requireInitialized()
        return try {
            val dto = supabase.from("user")
                .select {
                    filter {
                        eq("user_id", userId.toString())
                    }
                }
                .decodeSingle<UserDTO>()

            mapUserDTOToDomain(dto)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun saveUser(user: User): Boolean {
        requireInitialized()
        println("saving user: ${user.email}")
        return try {
            val dto = mapUserDomainToDTO(user)
            supabase.from("user")
                .insert(dto)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun updateUser(user: User): Boolean {
        requireInitialized()
        return try {
            val dto = mapUserDomainToDTO(user)
            supabase.from("user")
                .update(dto) {
                    filter {
                        eq("user_id", user.id.toString())
                    }
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun deleteUser(userId: UUID): Boolean {
        requireInitialized()
        return try {
            supabase.from("user")
                .delete {
                    filter {
                        eq("user_id", userId.toString())
                    }
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ==================== TRIP OPERATIONS ====================

    override suspend fun getTripById(tripId: UUID): Trip? {
        requireInitialized()
        return try {
            val tripDTO = supabase.from("trip")
                .select {
                    filter {
                        eq("trip_id", tripId.toString())
                    }
                }
                .decodeSingle<TripDTO>()

            val userTripDTOs = supabase.from("user_trip")
                .select {
                    filter {
                        eq("trip_id", tripId.toString())
                    }
                }
                .decodeList<UserTripDTO>()

            val eventDTOs = supabase.from("event")
                .select {
                    filter {
                        eq("trip_id", tripId.toString())
                    }
                }
                .decodeList<EventDTO>()

            mapTripDTOToDomain(tripDTO, userTripDTOs, eventDTOs)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun getTripsByUserId(userId: UUID): MutableList<Trip> {
        requireInitialized()
        return try {
            val userTripDTOs = supabase.from("user_trip")
                .select {
                    filter {
                        eq("user_id", userId.toString())
                    }
                }
                .decodeList<UserTripDTO>()

            if (userTripDTOs.isEmpty()) return mutableListOf()

            val tripIds = userTripDTOs.map { UUID.fromString(it.trip_id) }

            val trips = tripIds.mapNotNull { tripId ->
                getTripById(tripId)
            }

            trips
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        } as MutableList<Trip>
    }

    override suspend fun saveTrip(trip: Trip): Boolean {
        requireInitialized()
        return try {
            val tripDTO = mapTripDomainToDTO(trip)
            supabase.from("trip")
                .insert(tripDTO)

            println("here: ${trip.users}")
            for (userId in trip.users) {
                println(userId)
                val userTripDTO = UserTripDTO(
                    user_id = userId.toString(),
                    trip_id = trip.id.toString(),
                    role = if (userId == trip.primaryUserId) "owner" else "member"
                )
                supabase.from("user_trip")
                    .insert(userTripDTO)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun updateTrip(trip: Trip): Boolean {
        requireInitialized()
        return try {
            val tripDTO = mapTripDomainToDTO(trip)
            supabase.from("trip")
                .update(tripDTO) {
                    filter {
                        eq("trip_id", trip.id.toString())
                    }
                }.decodeSingle<TripDTO>()

            println(tripDTO)

            supabase.from("user_trip")
                .delete {
                    filter {
                        eq("trip_id", trip.id.toString())
                    }
                }

            for (userId in trip.users) {
                val userTripDTO = UserTripDTO(
                    user_id = userId.toString(),
                    trip_id = trip.id.toString(),
                    role = if (userId == trip.primaryUserId) "owner" else "member"
                )
                supabase.from("user_trip")
                    .insert(userTripDTO)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun deleteTrip(tripId: UUID): Boolean {
        requireInitialized()
        println("reached here $tripId")
        return try {
            supabase.from("event")
                .delete {
                    filter {
                        isIn("trip_id", listOf(tripId.toString()))
                    }
                }

            supabase.from("user_trip")
                .delete {
                    filter {
                        isIn("trip_id", listOf(tripId.toString()))
                    }
                }

            supabase.from("trip")
                .delete {
                    filter {
                        isIn("trip_id", listOf(tripId.toString()))
                    }
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun addUserToTrip(tripId: UUID, userEmail: String): Boolean {
        requireInitialized()
        return try {
            val user = getUserByEmail(userEmail)!!

            val dto = UserTripDTO(
                user_id = user.id.toString(),
                trip_id = tripId.toString(),
                role = "member"
            )

            supabase.from("user_trip")
                .insert(dto)
            true
        } catch (e: Exception) {
            println("Here???")
            e.printStackTrace()
            false
        }
    }

    override suspend fun removeUserToTrip(tripId: UUID, userId: UUID): Boolean {
        requireInitialized()
        return try {
            supabase.from("user_trip")
                .delete {
                    filter {
                        and {
                            isIn("trip_id", listOf(tripId.toString()))
                            isIn("user_id", listOf(userId.toString()))
                        }
                    }
                }
            true
        } catch (e: Exception) {
            println("remove user failed")
            e.printStackTrace()
            false
        }
    }


    // ==================== EVENT OPERATIONS ====================

    override suspend fun getEventById(eventId: UUID): Event? {
        requireInitialized()
        return try {
            val eventDTO = supabase.from("event")
                .select {
                    filter {
                        eq("event_id", eventId.toString())
                    }
                }
                .decodeSingle<EventDTO>()

            when (eventDTO.event_type) {
                "accommodation" -> {
                    val accommodationDTO = supabase.from("accommodation_event")
                        .select {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                        .decodeSingle<AccommodationEventDTO>()
                    mapAccommodationDTOToDomain(eventDTO, accommodationDTO)
                }
                "transport" -> {
                    val transportDTO = supabase.from("transport_event")
                        .select {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                        .decodeSingle<TransportEventDTO>()
                    mapTransportDTOToDomain(eventDTO, transportDTO)
                }
                "activity" -> {
                    val activityDTO = supabase.from("activity_event")
                        .select {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                        .decodeSingle<ActivityEventDTO>()

                    val participantDTOs = supabase.from("activity_participant")
                        .select {
                            filter {
                                eq("activity_id", eventId.toString())
                            }
                        }
                        .decodeList<ActivityParticipantDTO>()

                    mapActivityDTOToDomain(eventDTO, activityDTO, participantDTOs)
                }
                "food" -> {
                    val foodDTO = supabase.from("food_event")
                        .select {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                        .decodeSingle<FoodEventDTO>()
                    mapFoodDTOToDomain(eventDTO, foodDTO)
                }
                else -> null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun getEventsByTripId(tripId: UUID): List<Event> {
        requireInitialized()
        return try {
            val eventDTOs = supabase.from("event")
                .select {
                    filter {
                        eq("trip_id", tripId.toString())
                    }
                }
                .decodeList<EventDTO>()

            if (eventDTOs.isEmpty()) return emptyList()

            val events = eventDTOs.mapNotNull { eventDTO ->
                getEventById(UUID.fromString(eventDTO.event_id))
            }
            events
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    override suspend fun saveEvent(event: Event, tripId: UUID): Boolean {
        println("EVENT TYPE1: ${event::class}")
        requireInitialized()
        return try {
            val eventDTO = mapEventDomainToDTO(event, tripId)
            supabase.from("event")
                .insert(eventDTO)

            println("EVENT TYPE: ${event::class}")
            // Save subtype
            when (event) {
                is Accommodation -> {
                    val accommodationDTO = mapAccommodationDomainToDTO(event)
                    supabase.from("accommodation_event")
                        .insert(accommodationDTO)
                }
                is Transport -> {
                    val transportDTO = mapTransportDomainToDTO(event)
                    supabase.from("transport_event")
                        .insert(transportDTO)
                }
                is Activity -> {
                    val activityDTO = mapActivityDomainToDTO(event)
                    supabase.from("activity_event")
                        .insert(activityDTO)

                    for (participantId in event.participants) {
                        val participantDTO = ActivityParticipantDTO(
                            activity_id = event.id.toString(),
                            user_id = participantId.toString()
                        )
                        supabase.from("activity_participant")
                            .insert(participantDTO)
                    }
                }
                is Food -> {
                    val foodDTO = mapFoodDomainToDTO(event)
                    supabase.from("food_event")
                        .insert(foodDTO)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun updateEvent(event: Event): Boolean {
        requireInitialized()
        return try {
            val existingEventDTO = supabase.from("event")
                .select {
                    filter {
                        eq("event_id", event.id.toString())
                    }
                }
                .decodeSingle<EventDTO>()

            val eventDTO = mapEventDomainToDTO(event, UUID.fromString(existingEventDTO.trip_id))
            supabase.from("event")
                .update(eventDTO) {
                    filter {
                        eq("event_id", event.id.toString())
                    }
                }

            when (event) {
                is Accommodation -> {
                    val accommodationDTO = mapAccommodationDomainToDTO(event)
                    supabase.from("accommodation_event")
                        .update(accommodationDTO) {
                            filter {
                                eq("event_id", event.id.toString())
                            }
                        }
                }
                is Transport -> {
                    val transportDTO = mapTransportDomainToDTO(event)
                    supabase.from("transport_event")
                        .update(transportDTO) {
                            filter {
                                eq("event_id", event.id.toString())
                            }
                        }
                }
                is Activity -> {
                    val activityDTO = mapActivityDomainToDTO(event)
                    supabase.from("activity_event")
                        .update(activityDTO) {
                            filter {
                                eq("event_id", event.id.toString())
                            }
                        }

                    supabase.from("activity_participant")
                        .delete {
                            filter {
                                eq("activity_id", event.id.toString())
                            }
                        }

                    for (participantId in event.participants) {
                        val participantDTO = ActivityParticipantDTO(
                            activity_id = event.id.toString(),
                            user_id = participantId.toString()
                        )
                        supabase.from("activity_participant")
                            .insert(participantDTO)
                    }
                }
                is Food -> {
                    val foodDTO = mapFoodDomainToDTO(event)
                    supabase.from("food_event")
                        .update(foodDTO) {
                            filter {
                                eq("event_id", event.id.toString())
                            }
                        }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun deleteEvent(eventId: UUID): Boolean {
        requireInitialized()
        return try {
            val eventDTO = supabase.from("event")
                .select {
                    filter {
                        eq("event_id", eventId.toString())
                    }
                }
                .decodeSingle<EventDTO>()

            when (eventDTO.event_type) {
                "accommodation" -> {
                    supabase.from("accommodation_event")
                        .delete {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                }
                "transport" -> {
                    supabase.from("transport_event")
                        .delete {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                }
                "activity" -> {
                    supabase.from("activity_participant")
                        .delete {
                            filter {
                                eq("activity_id", eventId.toString())
                            }
                        }
                    supabase.from("activity_event")
                        .delete {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                }
                "food" -> {
                    supabase.from("food_event")
                        .delete {
                            filter {
                                eq("event_id", eventId.toString())
                            }
                        }
                }
            }

            supabase.from("event")
                .delete {
                    filter {
                        eq("event_id", eventId.toString())
                    }
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ==================== MAPPING FUNCTIONS ====================

    private fun mapUserDTOToDomain(dto: UserDTO): User {
        val user = User(UUID.fromString(dto.user_id), dto.name, dto.email)
        user.name = dto.name
        return user
    }

    private fun mapUserDomainToDTO(user: User): UserDTO {
        val email = user.email

        return UserDTO(
            user_id = user.id.toString(),
            name = user.name,
            email = email
        )
    }

    private suspend fun mapTripDTOToDomain(
        tripDTO: TripDTO,
        userTripDTOs: List<UserTripDTO>,
        eventDTOs: List<EventDTO>
    ): Trip {
        val primaryUserId = userTripDTOs.firstOrNull { it.role == "owner" }?.user_id
            ?: userTripDTOs.firstOrNull()?.user_id
            ?: throw IllegalStateException("Trip must have at least one user")

        val tripProperties = TripProperties(
            price = tripDTO.price,
            destination = tripDTO.destination,
            intensity = TripPropertyIntensity.MEDIUM
        )

        val trip = Trip(
            name = tripDTO.name,
            primaryUserId = UUID.fromString(primaryUserId),
            startDate = LocalDate.parse(tripDTO.start_date),
            endDate = LocalDate.parse(tripDTO.end_date),
            tripProperties = tripProperties
        )

        for (eventDTO in eventDTOs) {
            val event = mapEventDTOToDomain(eventDTO)
            val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-DD HH:mm:ss")

            when (event) {
                is Transport -> {
                    val date = event.startDateTime.toLocalDate()
                    if (date !in trip.dayPlans){
                        trip.dayPlans[date] = DayPlan(date)
                    }

                    trip.dayPlans[date]?.events?.add(event.eventId)
                }
                is Activity -> {
                    val date = event.startDateTime.toLocalDate()
                    if (date !in trip.dayPlans) {
                        trip.dayPlans[date] = DayPlan(date)
                    }

                    trip.dayPlans[date]?.events?.add(event.eventId)
                }
                is Food -> {
                    val date = event.startDateTime.toLocalDate()
                    if (date !in trip.dayPlans) {
                        trip.dayPlans[date] = DayPlan(date)
                    }
                    trip.dayPlans[date]?.events?.add(event.eventId)
                }
                is Accommodation -> {
                    TODO("Figure out if accommodations go here")
                }
            }

        }

        // Set id from database (Trip.id is var, so we can set it)
        trip.id = UUID.fromString(tripDTO.trip_id)
        trip.users.clear()
        trip.users.addAll(userTripDTOs.map { UUID.fromString(it.user_id) })

        return trip
    }

    private fun mapTripDomainToDTO(trip: Trip): TripDTO {
        return TripDTO(
            trip_id = trip.id.toString(),
            name = trip.name,
            price = trip.tripProperties.price,
            start_date = trip.startDate.toString(),
            end_date = trip.endDate.toString(),
            origin = trip.tripProperties.origin,
            destination = trip.tripProperties.destination
        )
    }

    private suspend fun mapEventDTOToDomain(eventDTO: EventDTO): Event {
        // This is a helper that won't be used directly since we need subtype info
        when (eventDTO.event_type) {
            "accommodation" -> {
                val aDTO = supabase.from("accommodation_event").select {
                    filter {
                        isIn("event_id", listOf(eventDTO.event_id))
                    }
                }.decodeSingle<AccommodationEventDTO>()
                return mapAccommodationDTOToDomain(eventDTO, aDTO)
            }
            "transport" -> {
                val tDTO = supabase.from("transport_event").select {
                    filter {
                        isIn("event_id", listOf(eventDTO.event_id))
                    }
                }.decodeSingle<TransportEventDTO>()
                return mapTransportDTOToDomain(eventDTO, tDTO)
            }
            "activity" -> {
                val aDTO = supabase.from("activity_event").select {
                    filter {
                        isIn("event_id", listOf(eventDTO.event_id))
                    }
                }.decodeSingle<ActivityEventDTO>()

                val participantDTOs = supabase.from("activity_participant").select {
                    filter {
                        isIn("activity_id", listOf(eventDTO.event_id))
                    }
                }.decodeList<ActivityParticipantDTO>()
                return mapActivityDTOToDomain(eventDTO, aDTO, participantDTOs)
            }
            "food" -> {
                val fDTO = supabase.from("food_event").select {
                    filter {
                        isIn("event_id", listOf(eventDTO.event_id))
                    }
                }.decodeSingle<FoodEventDTO>()

                return mapFoodDTOToDomain(eventDTO, fDTO)
            }
            else -> {
                throw UnsupportedOperationException("Unsupported event type")
            }
        }
    }

    private fun mapEventDomainToDTO(event: Event, tripId: UUID): EventDTO {
        return EventDTO(
            event_id = event.id.toString(),
            name = event.name,
            description = event.description,
            location = event.location,
            cost = event.cost,
            is_booked = event.isBooked,
            source = event.source,
            event_type = when (event) {
                is Accommodation -> "accommodation"
                is Transport -> "transport"
                is Activity -> "activity"
                is Food -> "food"
                else -> throw UnsupportedOperationException("Unsupported event type")
            },
            trip_id = tripId.toString()
        )
    }

    private suspend fun mapAccommodationDTOToDomain(
        eventDTO: EventDTO,
        accommodationDTO: AccommodationEventDTO
    ): Accommodation {
        val tripDTO = try {
            supabase.from("trip").select {
                filter {
                    eq("trip_id", eventDTO.trip_id)
                }
            }
                .decodeSingle<TripDTO>()
        } catch (e: Exception) {
            null
        }

//         Use trip start/end dates as fallback, or use today/tomorrow
        val checkInDate = tripDTO?.let { LocalDate.parse(it.start_date) } ?: LocalDate.now()
        val checkOutDate = tripDTO?.let { LocalDate.parse(it.end_date) } ?: checkInDate.plusDays(1)

        return Accommodation(
            eventId = UUID.fromString(eventDTO.event_id),
            eventName = eventDTO.name,
            eventDescription = eventDTO.description,
            eventLocation = eventDTO.location,
            eventCost = eventDTO.cost,
            eventIsBooked = eventDTO.is_booked,
            checkInDate = checkInDate,
            checkOutDate = checkOutDate,
            checkInTime = accommodationDTO.check_in_time,
            checkOutTime = accommodationDTO.check_out_time,
            eventSource = eventDTO.source
        )
    }

    private fun mapAccommodationDomainToDTO(event: Accommodation): AccommodationEventDTO {
        return AccommodationEventDTO(
            event_id = event.id.toString(),
            check_in_time = event.checkInTime,
            check_out_time = event.checkOutTime
        )
    }

    private fun mapTransportDTOToDomain(
        eventDTO: EventDTO,
        transportDTO: TransportEventDTO
    ): Transport {
        return Transport(
            eventId = UUID.fromString(eventDTO.event_id),
            eventName = eventDTO.name,
            eventDescription = eventDTO.description,
            eventLocation = eventDTO.location,
            eventCost = eventDTO.cost,
            eventIsBooked = eventDTO.is_booked,
            startDateTime = LocalDateTime.parse(transportDTO.start_date_time),
            endDateTime = LocalDateTime.parse(transportDTO.end_date_time),
            transportType = transportDTO.transport_type,
            departureLocation = transportDTO.departure_location,
            arrivalLocation = transportDTO.arrival_location,
            eventSource = eventDTO.source
        )
    }

    private fun mapTransportDomainToDTO(event: Transport): TransportEventDTO {
        return TransportEventDTO(
            event_id = event.id.toString(),
            start_date_time = event.startDateTime.toString(),
            end_date_time = event.endDateTime.toString(),
            transport_type = event.transportType,
            departure_location = event.departureLocation,
            arrival_location = event.arrivalLocation
        )
    }

    private fun mapActivityDTOToDomain(
        eventDTO: EventDTO,
        activityDTO: ActivityEventDTO,
        participantDTOs: List<ActivityParticipantDTO>
    ): Activity {
        return Activity(
            eventId = UUID.fromString(eventDTO.event_id),
            eventName = eventDTO.name,
            eventDescription = eventDTO.description,
            eventLocation = eventDTO.location,
            eventCost = eventDTO.cost,
            eventIsBooked = eventDTO.is_booked,
            startDateTime = LocalDateTime.parse(activityDTO.start_date_time),
            endDateTime = LocalDateTime.parse(activityDTO.end_date_time),
            activityType = activityDTO.activity_type,
            requiresBooking = activityDTO.requires_booking,
            participants = participantDTOs.map { UUID.fromString(it.user_id) },
            eventSource = eventDTO.source
        )
    }

    private fun mapActivityDomainToDTO(event: Activity): ActivityEventDTO {
        return ActivityEventDTO(
            event_id = event.id.toString(),
            start_date_time = event.startDateTime.toString(),
            end_date_time = event.endDateTime.toString(),
            activity_type = event.activityType,
            requires_booking = event.requiresBooking
        )
    }

    private fun mapFoodDTOToDomain(
        eventDTO: EventDTO,
        foodDTO: FoodEventDTO
    ): Food {
        return Food(
            eventId = UUID.fromString(eventDTO.event_id),
            eventName = eventDTO.name,
            eventDescription = eventDTO.description,
            eventLocation = eventDTO.location,
            eventCost = eventDTO.cost,
            eventIsBooked = eventDTO.is_booked,
            startDateTime = LocalDateTime.parse(foodDTO.start_date_time),
            endDateTime = LocalDateTime.parse(foodDTO.end_date_time),
            mealType = foodDTO.meal_type,
            eventSource = eventDTO.source
        )
    }

    private fun mapFoodDomainToDTO(event: Food): FoodEventDTO {
        return FoodEventDTO(
            event_id = event.id.toString(),
            start_date_time = event.startDateTime.toString(),
            end_date_time = event.endDateTime.toString(),
            meal_type = event.mealType
        )
    }

    // ==================== REALTIME SUBSCRIPTIONS ====================

    override suspend fun subscribeToRealtimeUpdates(listener: RealtimeListener) {
        requireInitialized()

        println("DBRepository.subscribeToRealtimeUpdates: Starting subscription setup")
        println("DBRepository.subscribeToRealtimeUpdates: Setting realtimeListener to: ${listener::class.simpleName}")

        // Unsubscribe first (this will clear the old listener)
        unsubscribeFromRealtimeUpdates()

        // Now set the new listener AFTER unsubscribe
        realtimeListener = listener
        println("DBRepository.subscribeToRealtimeUpdates: realtimeListener is now: ${if (realtimeListener == null) "NULL" else "SET"}")

        // Launch subscriptions in separate coroutines so they don't block
        // Each collect() call runs indefinitely, so we need to launch them asynchronously
        println("DBRepository.subscribeToRealtimeUpdates: Launching subscription coroutines")
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching user table subscription")
            subscribeToUserTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching trip table subscription")
            subscribeToTripTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching event table subscription")
            subscribeToEventTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching user_trip table subscription")
            subscribeToUserTripTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching accommodation_event table subscription")
            subscribeToAccommodationEventTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching transport_event table subscription")
            subscribeToTransportEventTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching activity_event table subscription")
            subscribeToActivityEventTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching food_event table subscription")
            subscribeToFoodEventTable()
        }
        GlobalScope.launch {
            println("DBRepository.subscribeToRealtimeUpdates: Launching activity_participant table subscription")
            subscribeToActivityParticipantTable()
        }
        println("DBRepository.subscribeToRealtimeUpdates: All subscription coroutines launched")
    }

    override suspend fun unsubscribeFromRealtimeUpdates() {
        subscriptionChannels.forEach { channel ->
            try {
                channel.unsubscribe()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        subscriptionChannels.clear()
        realtimeListener = null
    }

    private suspend fun subscribeToUserTable() {
        try {
            val channel = supabase.channel("user_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "user"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val userDTO = Json.decodeFromString<UserDTO>(recordJson)
                    val user = mapUserDTOToDomain(userDTO)

                    when (action) {
                        is PostgresAction.Insert -> realtimeListener?.onUserChanged(ChangeType.INSERT, user)
                        is PostgresAction.Update -> realtimeListener?.onUserChanged(ChangeType.UPDATE, user)
                        is PostgresAction.Delete -> realtimeListener?.onUserChanged(ChangeType.DELETE, user)
                        else -> {}
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            // Note: collect() runs indefinitely, so code after it never executes
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToTripTable() {
        try {
            println("DBRepository: Setting up trip table subscription")
            val channel = supabase.channel("trip_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "trip"
            }
            println("DBRepository: Subscribing to trip channel")
            channel.subscribe()
            subscriptionChannels.add(channel)
            println("DBRepository: Trip channel subscribed, starting to collect changes")

            // collect() runs indefinitely, so this will never return
            changeFlow.collect { action ->
                try {
                    println("DBRepository: Received trip change action: ${action::class.simpleName}")
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> {
                            println("DBRepository: Unknown action type, skipping")
                            return@collect
                        }
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    println("DBRepository: Parsed record JSON")

                    when (action) {
                        is PostgresAction.Insert, is PostgresAction.Update -> {
                            val tripDTO = Json.decodeFromString<TripDTO>(recordJson)
                            val tripId = UUID.fromString(tripDTO.trip_id)
                            println("DBRepository: Trip UPDATE received for tripId: $tripId")
                            val trip = getTripById(tripId)
                            if (trip == null) {
                                println("DBRepository: getTripById returned null for tripId: $tripId")
                            } else {
                                println("DBRepository: Got trip ${trip.id}, name=${trip.name}, startDate=${trip.startDate}, endDate=${trip.endDate}")
                            }
                            val changeType = if (action is PostgresAction.Insert) ChangeType.INSERT else ChangeType.UPDATE
                            println("DBRepository: Calling onTripChanged with changeType=$changeType")
                            println("DBRepository: realtimeListener is ${if (realtimeListener == null) "NULL" else "SET"}")
                            realtimeListener?.onTripChanged(changeType, trip)
                            println("DBRepository: onTripChanged call completed")
                        }
                        is PostgresAction.Delete -> {
                            val tripDTO = Json.decodeFromString<TripDTO>(recordJson)
                            // We construct a partial trip object just for ID reference or basic info
                            val tripProperties = TripProperties(
                                price = tripDTO.price,
                                destination = tripDTO.destination,
                                intensity = TripPropertyIntensity.MEDIUM
                            )
                            val trip = Trip(
                                name = tripDTO.name,
                                primaryUserId = UUID.randomUUID(), // Placeholder
                                startDate = LocalDate.parse(tripDTO.start_date),
                                endDate = LocalDate.parse(tripDTO.end_date),
                                tripProperties = tripProperties
                            )
                            trip.id = UUID.fromString(tripDTO.trip_id)
                            realtimeListener?.onTripChanged(ChangeType.DELETE, trip)
                        }
                        else -> {}
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToEventTable() {
        try {
            val channel = supabase.channel("event_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "event"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)

                    when (action) {
                        is PostgresAction.Insert, is PostgresAction.Update -> {
                            val eventDTO = Json.decodeFromString<EventDTO>(recordJson)
                            val eventId = UUID.fromString(eventDTO.event_id)
                            val event = getEventById(eventId)
                            val changeType = if (action is PostgresAction.Insert) ChangeType.INSERT else ChangeType.UPDATE
                            realtimeListener?.onEventChanged(changeType, event)
                        }
                        is PostgresAction.Delete -> {
                            realtimeListener?.onEventChanged(ChangeType.DELETE, null)
                        }
                        else -> {}
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToUserTripTable() {
        try {
            val channel = supabase.channel("user_trip_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "user_trip"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val userTripDTO = Json.decodeFromString<UserTripDTO>(recordJson)
                    val tripId = UUID.fromString(userTripDTO.trip_id)
                    val userId = UUID.fromString(userTripDTO.user_id)

                    val changeType = if (action is PostgresAction.Insert) ChangeType.INSERT else ChangeType.DELETE
                    realtimeListener?.onUserTripChanged(changeType, tripId, userId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToAccommodationEventTable() {
        try {
            val channel = supabase.channel("accommodation_event_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "accommodation_event"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val dto = Json.decodeFromString<AccommodationEventDTO>(recordJson)
                    val eventId = UUID.fromString(dto.event_id)

                    val changeType = when (action) {
                        is PostgresAction.Insert -> ChangeType.INSERT
                        is PostgresAction.Update -> ChangeType.UPDATE
                        is PostgresAction.Delete -> ChangeType.DELETE
                        else -> return@collect
                    }
                    realtimeListener?.onAccommodationEventChanged(changeType, eventId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToTransportEventTable() {
        try {
            val channel = supabase.channel("transport_event_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "transport_event"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val dto = Json.decodeFromString<TransportEventDTO>(recordJson)
                    val eventId = UUID.fromString(dto.event_id)

                    val changeType = when (action) {
                        is PostgresAction.Insert -> ChangeType.INSERT
                        is PostgresAction.Update -> ChangeType.UPDATE
                        is PostgresAction.Delete -> ChangeType.DELETE
                        else -> return@collect
                    }
                    realtimeListener?.onTransportEventChanged(changeType, eventId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToActivityEventTable() {
        try {
            val channel = supabase.channel("activity_event_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "activity_event"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val dto = Json.decodeFromString<ActivityEventDTO>(recordJson)
                    val eventId = UUID.fromString(dto.event_id)

                    val changeType = when (action) {
                        is PostgresAction.Insert -> ChangeType.INSERT
                        is PostgresAction.Update -> ChangeType.UPDATE
                        is PostgresAction.Delete -> ChangeType.DELETE
                        else -> return@collect
                    }
                    realtimeListener?.onActivityEventChanged(changeType, eventId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToFoodEventTable() {
        try {
            val channel = supabase.channel("food_event_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "food_event"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Update -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val dto = Json.decodeFromString<FoodEventDTO>(recordJson)
                    val eventId = UUID.fromString(dto.event_id)

                    val changeType = when (action) {
                        is PostgresAction.Insert -> ChangeType.INSERT
                        is PostgresAction.Update -> ChangeType.UPDATE
                        is PostgresAction.Delete -> ChangeType.DELETE
                        else -> return@collect
                    }
                    realtimeListener?.onFoodEventChanged(changeType, eventId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun subscribeToActivityParticipantTable() {
        try {
            val channel = supabase.channel("activity_participant_changes")
            val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "activity_participant"
            }
            changeFlow.collect { action ->
                try {
                    val record = when (action) {
                        is PostgresAction.Insert -> action.record
                        is PostgresAction.Delete -> action.oldRecord
                        else -> return@collect
                    }
                    val recordJson = Json.encodeToString(JsonObject.serializer(), record)
                    val dto = Json.decodeFromString<ActivityParticipantDTO>(recordJson)
                    val activityId = UUID.fromString(dto.activity_id)
                    val userId = UUID.fromString(dto.user_id)

                    val changeType = if (action is PostgresAction.Insert) ChangeType.INSERT else ChangeType.DELETE
                    realtimeListener?.onActivityParticipantChanged(changeType, activityId, userId)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            channel.subscribe()
            subscriptionChannels.add(channel)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun requireInitialized() {
        if (!isInitialized) {
            throw IllegalStateException("Database repository not initialized. Call initialize() first.")
        }
    }
}