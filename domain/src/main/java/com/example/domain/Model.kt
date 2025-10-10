package com.example.domain

/**
 * Model class to manage a collection of events
 * Uses a map to store events by their ID for efficient lookup
 */
class Model {
    private val events: MutableMap<Int, Event> = mutableMapOf()
    private val trips: MutableMap<Int, Trip> = mutableMapOf()
    /**
     * Add an event to the model
     * @param event The event to add
     * @throws IllegalArgumentException if an event with the same ID already exists
     */
    fun addEvent(event: Event) {
        if (events.containsKey(event.id)) {
            throw IllegalArgumentException("Event with ID ${event.id} already exists")
        }
        events[event.id] = event
    }
    
    /**
     * Get an event by its ID
     * @param id The ID of the event to retrieve
     * @return The event if found, null otherwise
     */
    fun getEvent(id: Int): Event? {
        return events[id]
    }
    
    /**
     * Remove an event by its ID
     * @param id The ID of the event to remove
     * @return The removed event if found, null otherwise
     */
    fun removeEvent(id: Int): Event? {
        return events.remove(id)
    }
    
    /**
     * Get all events as a list
     * @return List of all events
     */
    fun getAllEvents(): List<Event> {
        return events.values.toList()
    }
    
    /**
     * Get all event IDs
     * @return Set of all event IDs
     */
    fun getAllEventIds(): Set<Int> {
        return events.keys.toSet()
    }
    
    /**
     * Check if an event exists with the given ID
     * @param id The ID to check
     * @return True if event exists, false otherwise
     */
    fun hasEvent(id: Int): Boolean {
        return events.containsKey(id)
    }
    
    /**
     * Get the total number of events
     * @return Number of events in the model
     */
    fun getEventCount(): Int {
        return events.size
    }
    
    /**
     * Clear all events from the model
     */
    fun clearAllEvents() {
        events.clear()
    }
    
    /**
     * Get events by type
     * @param eventType The class type to filter by
     * @return List of events of the specified type
     */
    inline fun <reified T : Event> getEventsByType(): List<T> {
        return events.values.filterIsInstance<T>()
    }
    
    /**
     * Get accommodation events
     * @return List of accommodation events
     */
    fun getAccommodations(): List<Accommodation> {
        return getEventsByType<Accommodation>()
    }
    
    /**
     * Get transport events
     * @return List of transport events
     */
    fun getTransports(): List<Transport> {
        return getEventsByType<Transport>()
    }
    
    /**
     * Get activity events
     * @return List of activity events
     */
    fun getActivities(): List<Activity> {
        return getEventsByType<Activity>()
    }
    
    /**
     * Get food events
     * @return List of food events
     */
    fun getFoods(): List<Food> {
        return getEventsByType<Food>()
    }
}