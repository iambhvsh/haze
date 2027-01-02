package `in`.iambhvsh.haze.domain.model

import kotlin.random.Random

/** Indices are persisted, so only append new values; out-of-range indices wrap when drawn. */
data class StreamFace(
    val shape: Int,
    val color: Int,
    val eyes: Int,
    val mouth: Int,
    val extra: Int,
    val blush: Boolean
) {
    companion object {
        const val SHAPES = 15
        const val COLORS = 12
        const val EYES = 7
        const val MOUTHS = 7
        const val EXTRAS = 13

        /** First ten correspond to legacy profile icons. */
        val Characters = listOf(
            StreamFace(1, 0, 3, 2, 1, true), // fox
            StreamFace(2, 1, 0, 1, 6, false), // hero
            StreamFace(3, 2, 1, 1, 7, true), // star of the show
            StreamFace(0, 3, 0, 0, 3, true), // 3D glasses
            StreamFace(4, 4, 6, 1, 11, false), // gamer
            StreamFace(7, 5, 1, 4, 10, true), // singer
            StreamFace(6, 6, 5, 0, 9, true), // sprout
            StreamFace(7, 7, 0, 3, 5, false), // robot
            StreamFace(8, 8, 3, 0, 8, true), // blossom
            StreamFace(9, 9, 2, 5, 4, true), // popcorn
            StreamFace(10, 10, 3, 4, 0, true), // ghost
            StreamFace(11, 5, 3, 2, 2, true), // bear
            StreamFace(12, 11, 2, 6, 12, true), // director
            StreamFace(13, 2, 4, 0, 4, true) // asleep in the cinema
        )

        fun random(random: Random = Random) = StreamFace(
            random.nextInt(SHAPES),
            random.nextInt(COLORS),
            random.nextInt(EYES),
            random.nextInt(MOUTHS),
            random.nextInt(EXTRAS),
            random.nextBoolean()
        )
    }
}

/** Saved as `face:...` with an optional local-only `;photo:<filename>` suffix. */
data class ProfilePicture(val face: StreamFace, val photo: String? = null) {

    fun encode(): String = with(face) { "$FACE$shape.$color.$eyes.$mouth.$extra.${if (blush) 1 else 0}" } +
        photo?.let { PHOTO + it }.orEmpty()

    companion object {
        private const val FACE = "face:"
        private const val PHOTO = ";photo:"

        /** Restricts photo references to bare filenames to prevent path traversal. */
        private val PhotoName = Regex("[A-Za-z0-9-]+\\.jpg")

        private val OldKeys = listOf("fox", "rocket", "star", "face", "game", "music", "leaf", "robot", "sparkle", "icecream")

        fun decode(saved: String?): ProfilePicture {
            val text = saved.orEmpty()
            val parts = text.substringBefore(PHOTO).takeIf { it.startsWith(FACE) }
                ?.removePrefix(FACE)?.split('.')?.mapNotNull { it.toIntOrNull() }
            val face = if (parts?.size == 6) StreamFace(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5] == 1)
            else StreamFace.Characters[OldKeys.indexOf(text).coerceAtLeast(0)]
            return ProfilePicture(face, text.substringAfter(PHOTO, "").takeIf(PhotoName::matches))
        }

        fun withoutPhoto(saved: String): String = saved.substringBefore(PHOTO)
    }
}
