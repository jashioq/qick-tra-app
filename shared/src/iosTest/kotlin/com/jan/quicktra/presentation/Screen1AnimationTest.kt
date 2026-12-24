package com.jan.quicktra.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jan.quicktra.domain.model.Translation
import com.jan.quicktra.presentation.main.screen1.Screen1Action
import com.jan.quicktra.presentation.main.screen1.Screen1Content
import com.jan.quicktra.presentation.main.screen1.Screen1Error
import com.jan.quicktra.presentation.main.screen1.Screen1State
import com.jan.quicktra.ui.glass.Frost
import com.jan.quicktra.ui.glass.FrostedBackground
import com.jan.quicktra.ui.glass.GlassScene
import com.jan.quicktra.ui.glass.LightState
import com.jan.quicktra.ui.glass.Pixels
import com.jan.quicktra.ui.glass.pixels
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

// In dp and in pixels. Small, because every pixel of every frame goes through the shaders.
private const val WIDTH = 220
private const val HEIGHT = 420

// 30 frames per second, to keep the test short.
private const val FRAME_MILLIS = 32

// How far an edge may move within a frame, in dp.
private const val MAX_STEP = 16

// The gap of 12 dp and what the round corner of the upper plate adds to it on the measured line.
private const val MIN_GAP = 16

/** Measures the plates in every single frame. */
class Screen1AnimationTest {

    private val old = List(3) { translation(id = 3L - it, phrase = "古い") }
    private var state by mutableStateOf(Screen1State(text = "eki", translations = old))
    private var time = 0L

    private val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
        MaterialTheme {
            // An even light that stands still, so that only the plates change.
            GlassScene(
                light = LightState(Offset(0.5f, 0.5f), radius = 3_000.dp),
                frost = Frost(grainStrength = 0f),
            ) {
                FrostedBackground()
                Screen1Content(
                    state = state,
                    onAction = {
                        if (it == Screen1Action.NewTranslationShown) {
                            state = state.copy(newTranslationId = null)
                        }
                    },
                )
            }
        }
    }

    @AfterTest
    fun close() = scene.close()

    @Test
    fun platesNeitherOverlapNorJump() {
        run(millis = 250)
        assertEquals(4, plates.size, "$plates")

        state = state.copy(isTranslating = true)
        run(millis = 1_500)
        reply("すみません、駅は")
        run(millis = 3_200)

        assertEquals(null, state.newTranslationId)
        assertEquals(5, plates.size, "$plates")
    }

    @Test
    fun aReplyDuringTheMeltingWaitsForItsEnd() {
        run(millis = 250)
        state = state.copy(isTranslating = true)
        run(millis = 200)
        reply("はい")
        run(millis = 3_200)

        assertEquals(null, state.newTranslationId)
        assertEquals(5, plates.size, "$plates")
    }

    @Test
    fun afterAFailureTheBarComesBack() {
        run(millis = 250)
        val before = plates
        state = state.copy(isTranslating = true)
        run(millis = 1_500)
        state = state.copy(isTranslating = false, error = Screen1Error.TranslationFailed)
        run(millis = 900)
        assertEquals(before.size + 1, plates.size, "$plates")

        state = state.copy(error = null)
        run(millis = 600)
        assertEquals(before, plates)
    }

    @Test
    fun theBarScrollsWithTheList() {
        state = state.copy(translations = List(9) { translation(id = 9L - it, phrase = "古い") })
        run(millis = 250)
        val before = plates

        scene.sendPointerEvent(
            eventType = PointerEventType.Scroll,
            position = Offset(WIDTH / 2f, HEIGHT / 2f),
            scrollDelta = Offset(0f, 0.5f),
        )
        // A step of the wheel is a jump.
        run(millis = 1_000, mayJump = true)

        val moved = before.first().last - plates.first().last
        assertTrue(moved > 0, "$before -> $plates")
        // The second plate is the first translation.
        assertEquals(moved, before[1].last - plates[1].last, "$before -> $plates")
    }

    private fun reply(phrase: String) {
        state = state.copy(
            text = "",
            isTranslating = false,
            translations = listOf(translation(id = 4, phrase)) + old,
            newTranslationId = 4,
        )
    }

    private var plates = emptyList<IntRange>()

    private fun run(millis: Int, mayJump: Boolean = false) = repeat(millis / FRAME_MILLIS) {
        val image = scene.render(time)
        time += FRAME_MILLIS * 1_000_000L
        val now = platesIn(image.pixels())
        // The first frames only find out where everything is.
        if (!mayJump && plates.isNotEmpty() && time > 160_000_000L) checkStep(plates, now)
        plates = now
    }

    private fun checkStep(before: List<IntRange>, now: List<IntRange>) {
        val at = "at ${time / 1_000_000} ms: $before -> $now"
        now.zipWithNext { upper, lower ->
            assertTrue(lower.first - upper.last >= MIN_GAP, "overlap $at")
        }
        assertTrue(before.all { it.isCloseToOneOf(now) }, "jump $at")
        assertTrue(now.all { it.isCloseToOneOf(before) }, "jump $at")
    }

    /** Or so small that it is just appearing or disappearing. */
    private fun IntRange.isCloseToOneOf(plates: List<IntRange>) = last - first <= MAX_STEP ||
        plates.any { abs(it.first - first) <= MAX_STEP && abs(it.last - last) <= MAX_STEP }

    /**
     * Top and bottom of the plates, along a line through their right ends. Nothing is etched there.
     * Their corners are round there, so high plates look 5 dp shorter at both ends.
     */
    private fun platesIn(pixels: Pixels): List<IntRange> {
        val x = WIDTH - (24 + 12)
        val background = 8
        fun light(x: Int, y: Int) = (0..2).sumOf { pixels.channel(x, y, it) }
        val found = mutableListOf<IntRange>()
        for (y in 0 until HEIGHT) {
            if (light(x, y) < light(background, y) * 1.25f) continue
            val last = found.lastOrNull()
            if (last != null && y - last.last <= 4) {
                found[found.lastIndex] = last.first..y
            } else {
                found += y..y
            }
        }
        return found
    }

    private fun translation(id: Long, phrase: String) = Translation(
        id = id,
        sourceText = "",
        targetLanguage = "en",
        phrase = phrase,
        translation = "",
        words = emptyList(),
        explanation = "",
        createdAt = Instant.fromEpochMilliseconds(0),
    )
}
