package `in`.iambhvsh.haze.data.extensions

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.StringRes
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionCatalog
import `in`.iambhvsh.haze.domain.model.ExtensionManifest
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.domain.model.ExtensionUsage
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import java.io.IOException

internal fun buildManifests(
    snapshots: Map<String, CachedRepoSnapshot>,
    parser: ExtensionIndexParser
): List<ExtensionManifest> = snapshots.entries
    .flatMap { (repoId, snapshot) ->
        snapshot.extensions.mapNotNull { parser.toManifest(it, repoId) }
    }
    .distinctBy { it.key }

internal fun collectBulkUpdates(
    manifests: List<ExtensionManifest>,
    installs: Map<String, InstallRecord>
): Map<String, InstallRecord> = manifests
    .filter { manifest ->
        val record = installs[manifest.key]
        record != null && manifest.versionCode > record.versionCode
    }
    .associate { manifest ->
        manifest.key to installs.getValue(manifest.key).copy(versionCode = manifest.versionCode)
    }

internal fun buildExtensionCatalog(
    manifests: List<ExtensionManifest>,
    repos: List<ExtensionRepo>,
    store: ExtensionStateStore,
    isSyncing: Boolean
): ExtensionCatalog = ExtensionCatalog(
    repos = repos,
    extensions = buildRankedExtensions(manifests, store),
    isSyncing = isSyncing,
    lastSyncedAt = store.lastSyncedAt(),
    syncError = repos.firstNotNullOfOrNull { it.error }
)

/** Carries over the pre-marketplace on/off state so upgrading users keep their line-up. */
internal fun migrateLegacyExtensionInstalls(
    manifests: List<ExtensionManifest>,
    store: ExtensionStateStore
) {
    val officialId = BundledExtensionCatalog.OFFICIAL_REPO_ID
    val official = manifests.filter { it.repoId == officialId }
    if (official.isEmpty()) return

    val installs = store.installs()
    val migrated = official.mapNotNull { manifest ->
        if (installs.containsKey(manifest.key)) return@mapNotNull null
        val legacyEnabled = store.legacyInstallState(manifest.id) ?: return@mapNotNull null
        manifest.key to InstallRecord(
            versionCode = manifest.versionCode,
            enabled = legacyEnabled,
            installedAt = System.currentTimeMillis()
        )
    }.toMap()

    if (migrated.isNotEmpty()) store.putInstalls(migrated)
    store.clearLegacyState(official.map { it.id })
}

/** `installedByDefault` entries are seeded once so user removals persist across refreshes. */
internal fun seedDefaultExtensionInstalls(
    manifests: List<ExtensionManifest>,
    store: ExtensionStateStore
) {
    val installs = store.installs()
    val alreadySeeded = store.seededKeys()
    val candidates = manifests.filter { it.installedByDefault && it.isSupported }
    val seeded = candidates
        .filter { !installs.containsKey(it.key) && it.key !in alreadySeeded }
        .associate { manifest ->
            manifest.key to InstallRecord(
                versionCode = manifest.versionCode,
                enabled = true,
                installedAt = System.currentTimeMillis()
            )
        }
    if (seeded.isNotEmpty()) store.putInstalls(seeded)
    store.markSeeded(candidates.map { it.key })
}

internal fun buildRankedExtensions(
    manifests: List<ExtensionManifest>,
    store: ExtensionStateStore
): List<MarketplaceExtension> {
    val installs = store.installs()
    val usage = store.usage()
    val order = store.sourceOrder().withIndex().associate { (index, key) -> key to index }
    // The user's ranking first; the rest by the catalog's priority, as before ranking existed.
    val ranked = manifests.sortedWith(
        compareBy<ExtensionManifest> { order[it.key] ?: Int.MAX_VALUE }
            .thenBy { it.engine.priority }
            .thenBy { it.name.lowercase() }
    )
    return ranked.map { manifest ->
        val record = installs[manifest.key]
        val stats = usage[manifest.key]
        MarketplaceExtension(
            manifest = manifest,
            isInstalled = record != null,
            isEnabled = record?.enabled == true,
            installedVersionCode = record?.versionCode ?: 0,
            installedAt = record?.installedAt ?: 0L,
            usage = ExtensionUsage(
                successes = stats?.successes ?: 0,
                failures = stats?.failures ?: 0
            )
        )
    }
}

internal fun toExtensionRepo(
    repoId: String,
    snapshot: CachedRepoSnapshot,
    error: String?
) = ExtensionRepo(
    id = repoId,
    url = snapshot.url,
    name = snapshot.name.ifEmpty { snapshot.url },
    description = snapshot.description,
    iconUrl = snapshot.iconUrl,
    website = snapshot.website,
    isBuiltIn = repoId == BundledExtensionCatalog.OFFICIAL_REPO_ID,
    lastSyncedAt = snapshot.fetchedAt,
    extensionCount = snapshot.extensions.size,
    error = error
)

internal fun describeRepoFailure(
    context: Context,
    error: Throwable,
    @StringRes fallback: Int
): String = when (error) {
    is RepoException -> error.message ?: context.getString(fallback)
    is IOException -> context.getString(
        if (isNetworkOnline(context)) R.string.st_could_not_reach_repo else R.string.st_repo_no_internet
    )
    // Also kotlinx.serialization's errors: the link answered with something that isn't JSON.
    is IllegalArgumentException -> context.getString(R.string.st_repo_not_valid)
    else -> context.getString(fallback)
}

private fun isNetworkOnline(context: Context): Boolean {
    val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
