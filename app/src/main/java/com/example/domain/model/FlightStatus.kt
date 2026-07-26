package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StatusActiveColor
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusDelayedColor
import com.example.ui.theme.StatusLandedColor
import com.example.ui.theme.StatusScheduledColor

enum class FlightStatus(val displayName: String, val color: Color) {
    ACTIVE("En Vuelo", StatusActiveColor),
    SCHEDULED("Programado", StatusScheduledColor),
    DELAYED("Retrasado", StatusDelayedColor),
    LANDED("Aterrizado", StatusLandedColor),
    CANCELLED("Cancelado", StatusCancelledColor);

    companion object {
        fun fromCode(code: String?): FlightStatus {
            return when (code?.lowercase()) {
                "active", "en_vuelo", "en vuelo", "in_air" -> ACTIVE
                "scheduled", "programado" -> SCHEDULED
                "delayed", "retrasado" -> DELAYED
                "landed", "aterrizado" -> LANDED
                "cancelled", "cancelado" -> CANCELLED
                else -> ACTIVE
            }
        }
    }
}
