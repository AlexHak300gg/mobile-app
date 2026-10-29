package org.example.domain.auth

import java.util.UUID

/** Генерация идентификаторов. */
object UuidGenerator {

    /**
     * Уникальный UUID версии 4 (UUIDv4) в каноничном виде.
     * Присваивается пользователю один раз при регистрации.
     */
    fun v4(): String = UUID.randomUUID().toString()
}
