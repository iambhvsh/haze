package `in`.iambhvsh.haze.data.extensions

import android.content.Context
import `in`.iambhvsh.haze.data.remote.HazeCloud
import `in`.iambhvsh.haze.domain.model.ExtensionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Official repository bundled in the APK so fresh installs work offline. */
@Singleton
class BundledExtensionCatalog @Inject constructor(
    @ApplicationContext private val context: Context,
    private val parser: ExtensionIndexParser
) {
    fun load(): CachedRepoSnapshot? = read()?.withoutRetired()

    private fun read(): CachedRepoSnapshot? = runCatching {
        val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
        val repo = parser.parseRepo(raw)
        CachedRepoSnapshot(
            url = OFFICIAL_REPO_URL,
            name = repo.name?.trim().orEmpty().ifEmpty { "Haze Official" },
            description = repo.description?.trim().orEmpty(),
            iconUrl = repo.iconUrl,
            website = repo.website,
            fetchedAt = 0L,
            extensions = repo.extensions
        )
    }.getOrNull()

    /** Merges remote with bundled (higher `versionCode` wins), then drops `status: 0` (retired) entries. */
    fun reconcile(remote: CachedRepoSnapshot): CachedRepoSnapshot {
        val local = read() ?: return remote.withoutRetired()
        val merged = LinkedHashMap<String, ExtensionEntryDto>()
        remote.extensions.forEach { merged[it.id] = it }
        local.extensions.forEach { entry ->
            val current = merged[entry.id]
            if (current == null || entry.versionCode > current.versionCode) merged[entry.id] = entry
        }
        return remote.copy(extensions = merged.values.toList()).withoutRetired()
    }

    companion object {
        const val ASSET_PATH = "extensions/official-repo.json"
        const val OFFICIAL_REPO_URL = HazeCloud.EXTENSIONS_URL
        val OFFICIAL_REPO_ID: String = RepoUrlNormalizer.repoId(OFFICIAL_REPO_URL)
    }
}

/** The official repository without entries flagged down: there, `status: 0` means retired. */
internal fun CachedRepoSnapshot.withoutRetired(): CachedRepoSnapshot =
    copy(extensions = extensions.filter { it.status != ExtensionStatus.DOWN.code })
