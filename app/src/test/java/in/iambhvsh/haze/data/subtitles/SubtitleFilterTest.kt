package `in`.iambhvsh.haze.data.subtitles

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleFilterTest {

    @Test
    fun filtersStoryboardTrackUrlsAndLabels() {
        assertTrue(isStoryboardSubtitleTrack("https://cdn.example.com/thumbs/sprite-001.vtt"))
        assertTrue(isStoryboardSubtitleTrack("https://cdn.example.com/storyboard.vtt?token=abc"))
        assertTrue(isStoryboardSubtitleTrack("https://cdn.example.com/track.vtt", label = "Thumbnails"))
        assertTrue(isStoryboardSubtitleTrack("https://cdn.example.com/track.vtt", id = "sprite_0"))

        assertFalse(isStoryboardSubtitleTrack("https://cdn.example.com/subs/en.vtt", label = "English"))
        assertFalse(isStoryboardSubtitleTrack("https://cdn.example.com/subtitles/movie.srt", label = "English (SDH)"))
        assertFalse(isStoryboardSubtitleTrack("https://cdn.example.com/subs/ja.ass", label = "Japanese"))
    }

    @Test
    fun detectsSpriteSheetTileCues() {
        assertTrue("thumbs/sprite-001.jpg#xywh=480,540,160,90".isStoryboardCue())
        assertTrue("https://cdn.example.com/preview.webp?v=1#xywh=0,0,120,68".isStoryboardCue())
        assertFalse("Hello there.".isStoryboardCue())
        assertFalse("Chapter 1 #intro".isStoryboardCue())
    }
}
