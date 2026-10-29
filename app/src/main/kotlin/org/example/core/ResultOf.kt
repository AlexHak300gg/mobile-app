package org.example.core

inline fun <T> resultOf(block: () -> T): Result<T> = runCatching(block)
