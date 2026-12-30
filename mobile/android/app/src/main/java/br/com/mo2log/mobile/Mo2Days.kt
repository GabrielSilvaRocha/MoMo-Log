package br.com.mo2log.mobile

import java.time.LocalDate

/** Dias salvos como "2026-12-30". */
object Mo2Days {
    fun parse(value: String): LocalDate? {
        if (value.length != 10 || value[4] != '-' || value[7] != '-') return null
        return runCatching { LocalDate.parse(value) }.getOrNull()
    }
}
