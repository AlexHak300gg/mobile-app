package org.example.core

import kotlinx.coroutines.CancellationException

inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}
