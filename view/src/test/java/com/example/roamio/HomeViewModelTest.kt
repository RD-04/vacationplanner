package com.example.roamio

import com.example.domain.DBInterface
import com.example.domain.Trip
import com.example.model.DBRepository
import org.junit.Test

import org.junit.Assert.*
import java.time.LocalDate
import java.util.UUID
import com.example.model.MockRepository
import com.example.domain.Model
import com.example.domain.User
import kotlinx.coroutines.runBlocking
import org.junit.Before

class HomeViewModelTest {
    private lateinit var mockRepository: MockRepository
    private lateinit var dbInterface: DBInterface
    private lateinit var model: Model

    @Before
    fun setup() {
        mockRepository = MockRepository()
        dbInterface = DBInterface(mockRepository)
        runBlocking { dbInterface.initialize() }
        model = Model(dbInterface)
        // Initialize a user for the model (required for createTrip default parameter)
        val userId = UUID.randomUUID()
        val user = User(userId, "Test User", "test@example.com")

        runBlocking {dbInterface.saveUser(user)}
        model.user = user
    }

    @Test
    fun `Trip Creation`() {
        val viewModel = HomeViewModel(model)
        val numTrips = viewModel.trips.size

        runBlocking {
            viewModel.createTrip()
        }
        val numTripsUpdated = viewModel.trips.size
        assertEquals(numTrips, numTripsUpdated - 1)
    }
}