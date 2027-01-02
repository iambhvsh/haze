package `in`.iambhvsh.haze.data.extensions

import android.content.Context
import `in`.iambhvsh.haze.R
import kotlinx.coroutines.CancellationException

internal data class RepoFetchResult(
    val repoId: String,
    val snapshot: CachedRepoSnapshot?,
    val error: String?
)

internal fun loadInitialSnapshots(
    cache: ExtensionCacheStore,
    store: ExtensionStateStore,
    bundled: BundledExtensionCatalog
): LinkedHashMap<String, CachedRepoSnapshot> {
    val loaded = LinkedHashMap<String, CachedRepoSnapshot>()
    val officialId = BundledExtensionCatalog.OFFICIAL_REPO_ID
    val official = cache.read(officialId)?.let(bundled::reconcile)
        ?: bundled.load()
        ?: CachedRepoSnapshot(url = BundledExtensionCatalog.OFFICIAL_REPO_URL, name = "Haze Official")
    loaded[officialId] = official

    store.customRepos().forEach { record ->
        loaded[record.id] = cache.read(record.id)
            ?: CachedRepoSnapshot(url = record.url, name = record.name.ifEmpty { record.url })
    }
    return loaded
}

internal suspend fun fetchRepoTargets(
    targets: List<Pair<String, String>>,
    client: ExtensionRepoClient,
    cache: ExtensionCacheStore,
    bundled: BundledExtensionCatalog,
    context: Context
): List<RepoFetchResult> = targets.map { (repoId, url) ->
    runCatching { client.fetch(url) }
        .fold(
            onSuccess = { fetched ->
                cache.write(repoId, fetched)
                val snapshot = if (repoId == BundledExtensionCatalog.OFFICIAL_REPO_ID) {
                    bundled.reconcile(fetched)
                } else {
                    fetched
                }
                RepoFetchResult(repoId = repoId, snapshot = snapshot, error = null)
            },
            onFailure = { error ->
                if (error is CancellationException) throw error
                RepoFetchResult(
                    repoId = repoId,
                    snapshot = null,
                    error = describeRepoFailure(context, error, R.string.st_could_not_reach_repo)
                )
            }
        )
}

internal suspend fun fetchAndStoreCustomRepo(
    url: String,
    existingIds: Set<String>,
    client: ExtensionRepoClient,
    cache: ExtensionCacheStore,
    store: ExtensionStateStore,
    context: Context
): Result<Pair<String, CachedRepoSnapshot>> {
    val normalized = RepoUrlNormalizer.normalize(url)
        ?: return Result.failure(RepoException(context.getString(R.string.st_bad_repo_link)))
    val repoId = RepoUrlNormalizer.repoId(normalized)
    if (repoId in existingIds) {
        return Result.failure(RepoException(context.getString(R.string.st_repo_already_added)))
    }
    val fetched = client.fetch(normalized)
    if (fetched.extensions.isEmpty()) {
        return Result.failure(RepoException(context.getString(R.string.st_repo_no_extensions)))
    }
    cache.write(repoId, fetched)
    store.addCustomRepo(CustomRepoRecord(id = repoId, url = normalized, name = fetched.name))
    return Result.success(repoId to fetched)
}
