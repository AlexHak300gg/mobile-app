package org.example.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import org.example.BuildConfig

const val SUPABASE_URL_PLACEHOLDER = "https://your-project-ref.supabase.co"
const val SUPABASE_ANON_KEY_PLACEHOLDER = "your-anon-key"

/** Префиксы локальных хостов Supabase, доступные по http (эмулятор/устройство/кабель). */
private val LOCAL_HTTP_HOSTS = listOf(
    "http://127.0.0.1",
    "http://localhost",
    "http://10.0.2.2",
)

/** Частные диапазоны IPv4 (RFC 1918): 10.x, 172.16-31.x, 192.168.x — разрешены для LAN. */
private val LAN_IP_PREFIXES = listOf(
    "http://10.",
    "http://172.16.",
    "http://172.17.",
    "http://172.18.",
    "http://172.19.",
    "http://172.20.",
    "http://172.21.",
    "http://172.22.",
    "http://172.23.",
    "http://172.24.",
    "http://172.25.",
    "http://172.26.",
    "http://172.27.",
    "http://172.28.",
    "http://172.29.",
    "http://172.30.",
    "http://172.31.",
    "http://192.168.",
)

fun isSupabaseConfigured(url: String, anonKey: String): Boolean {
    val isLocalOrLan = url.startsWith("https://") ||
        LOCAL_HTTP_HOSTS.any { url.startsWith(it) } ||
        LAN_IP_PREFIXES.any { url.startsWith(it) }
    val realUrl = isLocalOrLan && url != SUPABASE_URL_PLACEHOLDER
    val realKey = anonKey.isNotBlank() && anonKey != SUPABASE_ANON_KEY_PLACEHOLDER
    return realUrl && realKey
}

object SupabaseClientProvider {

    val isConfigured: Boolean =
        isSupabaseConfigured(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
        ) {
            install(Auth)
            install(Postgrest)
            install(Realtime)
            install(Storage)
            install(Functions)
        }
    }
}
