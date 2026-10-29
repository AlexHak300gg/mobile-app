package org.example.domain.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PasswordHasherTest {

    @Test
    fun `same password and salt produce same hash`() {
        val salt = PasswordHasher.newSalt()
        assertEquals(
            PasswordHasher.hash("secret123", salt),
            PasswordHasher.hash("secret123", salt),
        )
    }

    @Test
    fun `different salts produce different hashes`() {
        assertNotEquals(
            PasswordHasher.hash("secret123", PasswordHasher.newSalt()),
            PasswordHasher.hash("secret123", PasswordHasher.newSalt()),
        )
    }

    @Test
    fun `matches checks password against stored hash`() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("secret123", salt)

        assertTrue(PasswordHasher.matches("secret123", salt, hash))
        assertTrue(!PasswordHasher.matches("wrong", salt, hash))
    }

    @Test
    fun `uuid v4 has canonical format`() {
        val id = UuidGenerator.v4()

        assertTrue(id.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")))
        assertNotEquals(id, UuidGenerator.v4())
    }

    @Test
    fun `validation accepts correct values`() {
        assertNull(AuthValidation.email("user@mail.com"))
        assertNull(AuthValidation.username("user_name"))
        assertNull(AuthValidation.password("123456"))
    }

    @Test
    fun `validation rejects wrong values`() {
        assertTrue(AuthValidation.email("not-an-email") != null)
        assertTrue(AuthValidation.email("") != null)
        assertTrue(AuthValidation.username("ab") != null)
        assertTrue(AuthValidation.password("12345") != null)
        assertTrue(AuthValidation.loginUsername("   ") != null)
        assertTrue(AuthValidation.loginPassword("") != null)
    }
}
