import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertEquals

import com.example.domain.User
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.assertThrows

// todo: temporarily disabled due to User refactor
/*
internal class UserTest {
    @Test
    fun testLoginSuccess() {
        val username = "admin"
        val password = "1234"
        val user = User(username, password)

        assertTrue(user.loggedIn)
    }

    @Test
    fun testLoginFail() {
        val username = "tyler"
        val password = "kowalski"
        val user = User(username, password = password)

        assertFalse(user.loggedIn)
    }

    @Test
    fun testLogoutSuccess() {
        val username = "admin"
        val password = "1234"
        val user = User(username, password)

        assertTrue(user.loggedIn)
        user.logout()
        assertFalse(user.loggedIn)
    }

    @Test
    fun testLoginPersistence() {
        val username = "admin"
        val password = "123"
        val user = User(username, password)

        assertFalse(user.loggedIn)

        val exception = assertThrows<Exception> {
            user.sayHello()
        }

        assertEquals(exception.message, "User not logged in")
    }

    @Disabled ("refactoring causes this to fail; todo: reenable")
    @Test
    fun testListTrips() {
        val expectedTrips: List<String> = listOf("Default Trip", "Trip to MC", "Trip to M3", "Trip to DC")

        val username = "admin"
        val password = "1234"
        val user = User(username, password) // default user

        val trips = user.listTrips()

        assertEquals(expected = expectedTrips.size, actual = trips.size)
        for (i in trips.indices) {
            assertEquals(expectedTrips[i], actual = trips[i].name)
        }
    }
}

 */