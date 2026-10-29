package org.example.data

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SupabaseConfigTest {

    @Test
    fun `real credentials are considered configured`() {
        assertTrue(isSupabaseConfigured("https://abc123.supabase.co", "eyJhbGciOi...anon"))
    }

    @Test
    fun `placeholder url is not configured`() {
        assertFalse(isSupabaseConfigured(SUPABASE_URL_PLACEHOLDER, "eyJhbGciOi...anon"))
    }

    @Test
    fun `placeholder key is not configured`() {
        assertFalse(
            isSupabaseConfigured("https://abc123.supabase.co", SUPABASE_ANON_KEY_PLACEHOLDER),
        )
    }

    @Test
    fun `local http hosts are allowed`() {
        assertTrue(isSupabaseConfigured("http://127.0.0.1:54321", "eyJhbGciOi...anon"))
        assertTrue(isSupabaseConfigured("http://localhost:54321", "eyJhbGciOi...anon"))
        assertTrue(isSupabaseConfigured("http://10.0.2.2:54321", "eyJhbGciOi...anon"))
    }

    @Test
    fun `plain http url for remote host is rejected`() {
        assertFalse(isSupabaseConfigured("http://example.com:54321", "eyJhbGciOi...anon"))
    }

    @Test
    fun `blank key is not configured`() {
        assertFalse(isSupabaseConfigured("https://abc123.supabase.co", "   "))
    }
}
