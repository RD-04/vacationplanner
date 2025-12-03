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

class TripViewModelTest {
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
    fun `Move next day`() {
        val primary = UUID.randomUUID()
        val name = "Test Trip Name"

        val trip = Trip(name, primary, startDate = LocalDate.now(), endDate = LocalDate.now().plusDays(3))

        val viewModel = TripViewModel(model, trip)

        val prevDisplayDate = viewModel.displayDate

        viewModel.displayNextDay()

        assertEquals(prevDisplayDate.plusDays(1), viewModel.displayDate)
    }

    @Test
    fun `Move forward and back day`() {
        val primary = UUID.randomUUID()
        val name = "Test Trip Name"

        val trip = Trip(name, primary, startDate = LocalDate.now(), endDate = LocalDate.now().plusDays(3))

        val viewModel = TripViewModel(model, trip)

        val prevDisplayDate = viewModel.displayDate

        viewModel.displayNextDay()
        viewModel.displayBackDay()

        assertEquals(prevDisplayDate, viewModel.displayDate)
    }
}