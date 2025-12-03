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

class LoginViewModelTest {
    private lateinit var mockRepository: MockRepository
    private lateinit var dbInterface: DBInterface
    private lateinit var model: Model

    @Before
    fun setup() {
        mockRepository = MockRepository()
        dbInterface = DBInterface(mockRepository)
        runBlocking { dbInterface.initialize() }
        model = Model(dbInterface)
    }

    @Test
    fun `Login Fail`() {
        val viewModel = LoginViewModel(model)

        viewModel.username = "jeff"
        viewModel.password = "avery"

        runBlocking {
            assertFalse(viewModel.login())
        }
    }
}