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
import com.example.domain.TripPropertyBudget
import com.example.domain.TripPropertyIntensity
import com.example.domain.User
import kotlinx.coroutines.runBlocking
import org.junit.Before

class TripSettingsViewModelTest {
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
    fun `Budget Update`() {
        val primary = UUID.randomUUID()
        val name = "Test Trip Name"

        val trip = Trip(name, primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        val viewModel = TripSettingsViewModel(model, trip)

        runBlocking {
            viewModel.updateBudgetLocal(TripPropertyBudget.EXPENSIVE)
        }
        assertEquals(TripPropertyBudget.EXPENSIVE, viewModel.budget)
    }

    @Test
    fun `Intensity Update`() {
        val primary = UUID.randomUUID()
        val name = "Test Trip Name"

        val trip = Trip(name, primary, startDate = LocalDate.now(), endDate = LocalDate.now())

        val viewModel = TripSettingsViewModel(model, trip)

        runBlocking {
            viewModel.updateIntensityLocal(TripPropertyIntensity.LOW)
        }
        assertEquals(TripPropertyIntensity.LOW, viewModel.intensity)
    }
}