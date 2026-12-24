package com.example.domain

import com.example.data.model.StageType
import com.example.data.model.StudyStage
import com.example.data.model.TimerPreferences
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import java.util.UUID

enum class PlanPreset(val label: String, val studyBlocks: Int, val subtitle: String) {
    QUICK("Quick Focus", 1, "1 session + prep & review"),
    STANDARD("Standard", 2, "2 sessions + breaks & review"),
    FULL("Full Cycle", 3, "Classic 8-stage Pomodoro plan"),
    DEEP("Deep Dive", 4, "4 sessions + extended cycle");

    fun estimatedTotalMinutes(prefs: TimerPreferences): Int =
        StudyPlanGenerator.generate(
            taskTitle = "Preview",
            subject = "General",
            studyBlocks = studyBlocks,
            prefs = prefs
        ).sumOf { it.durationMinutes }
}

object StudyPlanGenerator {

    fun generate(
        taskTitle: String,
        subject: String,
        studyBlocks: Int = 3,
        prefs: TimerPreferences = TimerPreferences(),
        language: AppLanguage = AppLanguage.fromCode(prefs.language)
    ): List<StudyStage> {
        val strings = stringsFor(language)
        val blocks = studyBlocks.coerceIn(1, 5)
        val prepMin = prefs.prepMinutes.coerceIn(1, 15)
        val studyMin = prefs.studyMinutes.coerceIn(5, 90)
        val shortBreakMin = prefs.shortBreakMinutes.coerceIn(1, 30)
        val longBreakMin = prefs.longBreakMinutes.coerceIn(5, 60)
        val reviewMin = prefs.reviewMinutes.coerceIn(2, 30)

        val stages = mutableListOf<StudyStage>()
        val cleanSubject = subject.ifBlank { "General" }

        // Stage 1: Preparation
        stages += StudyStage(
            id = newStageId(1),
            title = strings.stageTitle(StageType.PREP, 0),
            description = strings.stageDesc(StageType.PREP, cleanSubject, taskTitle, 0),
            durationMinutes = prepMin,
            type = StageType.PREP.name,
            done = false
        )

        var stepNumber = 2
        for (block in 1..blocks) {
            stages += StudyStage(
                id = newStageId(stepNumber++),
                title = strings.stageTitle(StageType.STUDY, block),
                description = strings.stageDesc(StageType.STUDY, cleanSubject, taskTitle, block),
                durationMinutes = studyMin,
                type = StageType.STUDY.name,
                done = false
            )

            // Add breaks after study blocks
            if (block < blocks) {
                stages += StudyStage(
                    id = newStageId(stepNumber++),
                    title = strings.stageTitle(StageType.SHORT_BREAK, block),
                    description = strings.stageDesc(StageType.SHORT_BREAK, cleanSubject, taskTitle, block),
                    durationMinutes = shortBreakMin,
                    type = StageType.SHORT_BREAK.name,
                    done = false
                )
            } else if (blocks >= 3) {
                // Full 8-stage plan includes Long Break before Final Review
                stages += StudyStage(
                    id = newStageId(stepNumber++),
                    title = strings.stageTitle(StageType.LONG_BREAK, block),
                    description = strings.stageDesc(StageType.LONG_BREAK, cleanSubject, taskTitle, block),
                    durationMinutes = longBreakMin,
                    type = StageType.LONG_BREAK.name,
                    done = false
                )
            } else if (blocks == 2) {
                stages += StudyStage(
                    id = newStageId(stepNumber++),
                    title = strings.stageTitle(StageType.SHORT_BREAK, block),
                    description = strings.stageDesc(StageType.SHORT_BREAK, cleanSubject, taskTitle, block),
                    durationMinutes = shortBreakMin,
                    type = StageType.SHORT_BREAK.name,
                    done = false
                )
            }
        }

        // Final Stage: Final Review
        stages += StudyStage(
            id = newStageId(stepNumber),
            title = strings.stageTitle(StageType.REVIEW, 0),
            description = strings.stageDesc(StageType.REVIEW, cleanSubject, taskTitle, 0),
            durationMinutes = reviewMin,
            type = StageType.REVIEW.name,
            done = false
        )

        return stages
    }

    fun blocksForTargetMinutes(targetMinutes: Int, prefs: TimerPreferences): Int {
        val unit = (prefs.studyMinutes + prefs.shortBreakMinutes).coerceAtLeast(10)
        val overhead = prefs.prepMinutes + prefs.reviewMinutes
        val raw = ((targetMinutes - overhead).coerceAtLeast(unit)) / unit
        return raw.coerceIn(1, 5)
    }

    private fun newStageId(index: Int): String =
        "st_${index}_${UUID.randomUUID().toString().take(6)}"
}
