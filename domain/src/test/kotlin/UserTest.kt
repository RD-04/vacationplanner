import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertEquals

import com.example.domain.User

internal class UserTest {
    @Test
    fun testLoginSuccess() {
        val username = "admin"
        val password = "1234"
        val user = User()

        assertTrue(user.login(username, password = password))
    }

    @Test
    fun testLoginFail() {
        val username = "tyler"
        val password = "kowalski"
        val user = User()

        assertFalse(user.login(username, password = password))
    }

    @Test
    fun testListTrips() {
        val expectedTrips: List<String> = listOf("Default Trip", "Trip to MC", "Trip to M3", "Trip to DC")

        val username = "admin"
        val password = "1234"
        val user = User() // default user
        user.login(username, password)

        val trips = user.listTrips()

        assertEquals(expected = expectedTrips.size, actual = trips.size)
        for (i in trips.indices) {
            assertEquals(expectedTrips[i], actual = trips[i])
        }
    }
}