package com.example.core.timer

/**
 * Timer operating modes for Focus Study Timer.
 */
enum class StudyTimerMode(
    val label: String,
    val subtitle: String
) {
    CYCLE_45_15(
        label = "45m Study / 15m Break",
        subtitle = "45 min deep study followed by a 15 min recharge break"
    ),
    OPEN_FOCUS(
        label = "Open Focus",
        subtitle = "No time limit — study as long as you need"
    )
}

/**
 * Active phase inside the 45-minute Study / 15-minute Break cycle.
 */
enum class StudyTimerPhase(
    val label: String,
    val badge: String
) {
    STUDY("45 min Study", "45m STUDY"),
    BREAK("15 min Break", "15m BREAK")
}

/**
 * Focus Timer Preset Modes (kept for backward compatibility).
 */
enum class StudyTimerPreset(
    val title: String,
    val minutes: Int,
    val subtitle: String
) {
    QUICK_START("Flexible Focus", 0, "No time limit, study as long as you need"),
    POMODORO("25m Goal", 25, "Target a standard Pomodoro block"),
    DEEP_FOCUS("45m Study / 15m Break", 45, "45 min deep study + 15 min break cycle"),
    EXAM_DRILL("60m Goal", 60, "Target full exam paper practice")
}

/**
 * State representation for the persistent study focus timer.
 * Supports both structured 45-min Study / 15-min Break cycles and Open Focus stopwatch tracking.
 */
data class StudyTimerState(
    val subjectId: String = "accounts",
    val subjectName: String = "Elements of Accounts",
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val startEpochMillis: Long? = null,
    val baseElapsedMillis: Long = 0L,
    val completedSessionsCount: Int = 0,
    val totalFocusedMinutes: Int = 0,
    val mode: StudyTimerMode = StudyTimerMode.CYCLE_45_15,
    val phase: StudyTimerPhase = StudyTimerPhase.STUDY,
    val studyDurationMinutes: Int = 45,
    val breakDurationMinutes: Int = 15,
    val completedCycles: Int = 0,
    val phaseBannerMessage: String? = null,
    val tickCounter: Long = 0L
) {
    val isBreakPhase: Boolean
        get() = mode == StudyTimerMode.CYCLE_45_15 && phase == StudyTimerPhase.BREAK

    val phaseTargetSeconds: Long
        get() = when (mode) {
            StudyTimerMode.CYCLE_45_15 -> {
                val mins = if (phase == StudyTimerPhase.STUDY) studyDurationMinutes else breakDurationMinutes
                mins * 60L
            }
            StudyTimerMode.OPEN_FOCUS -> 0L
        }

    /**
     * Total elapsed time in seconds for the current phase/session, excluding paused intervals.
     */
    val elapsedSeconds: Long
        get() {
            if (!isRunning || isPaused) return (baseElapsedMillis / 1000L).coerceAtLeast(0L)
            val currentInterval = if (startEpochMillis != null) {
                (System.currentTimeMillis() - startEpochMillis).coerceAtLeast(0L)
            } else 0L
            return ((baseElapsedMillis + currentInterval) / 1000L).coerceAtLeast(0L)
        }

    /**
     * Remaining seconds in the current 45m Study or 15m Break countdown (0 in Open Focus).
     */
    val remainingSeconds: Long
        get() = if (mode == StudyTimerMode.CYCLE_45_15) {
            (phaseTargetSeconds - elapsedSeconds).coerceAtLeast(0L)
        } else {
            0L
        }

    /**
     * UI representation of elapsed time (MM:SS or HH:MM:SS).
     */
    val formattedElapsedTime: String
        get() = formatSeconds(elapsedSeconds)

    /**
     * UI representation of remaining time in 45/15 mode, or "∞" in Open Focus mode.
     */
    val formattedRemainingTime: String
        get() = if (mode == StudyTimerMode.CYCLE_45_15) {
            formatSeconds(remainingSeconds)
        } else {
            "∞"
        }

    /**
     * Main timer readout shown inside the circular dial and floating bar.
     */
    val primaryDisplayTime: String
        get() = if (mode == StudyTimerMode.CYCLE_45_15) formattedRemainingTime else formattedElapsedTime

    /**
     * Smooth 0f..1f progress fraction for the circular dial.
     */
    val progressFraction: Float
        get() = if (mode == StudyTimerMode.CYCLE_45_15 && phaseTargetSeconds > 0L) {
            (elapsedSeconds.toFloat() / phaseTargetSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }

    private fun formatSeconds(totalSecs: Long): String {
        val safe = totalSecs.coerceAtLeast(0L)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }
}

/**
 * Record of a completed focus study session.
 */
data class FocusSessionRecord(
    val id: String,
    val subjectId: String,
    val subjectName: String,
    val durationMinutes: Int,
    val timestampEpochMillis: Long,
    val formattedTimestamp: String
)
