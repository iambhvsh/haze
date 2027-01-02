package `in`.iambhvsh.haze.data.extensions

import android.content.Context
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.ExtensionCatalog
import `in`.iambhvsh.haze.domain.model.ExtensionManifest
import `in`.iambhvsh.haze.domain.model.ExtensionRepo
import `in`.iambhvsh.haze.domain.model.MarketplaceExtension
import `in`.iambhvsh.haze.domain.repository.ExtensionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Extension marketplace backed by declarative repository manifests; no code is downloaded. */
@Singleton
class ExtensionRepositoryImpl @Inject constructor(
    private val client: ExtensionRepoClient,
    private val parser: ExtensionIndexParser,
    private val cache: ExtensionCacheStore,
    private val store: ExtensionStateStore,
    private val bundled: BundledExtensionCatalog,
    @ApplicationContext private val context: Context
) : ExtensionRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()
    private val lock = Any()

    private val snapshots = LinkedHashMap<String, CachedRepoSnapshot>()
    private val repoErrors = mutableMapOf<String, String?>()
    @Volatile
    private var manifests: List<ExtensionManifest> = emptyList()

    @Volatile
    private var loaded = false

    private val _catalog = MutableStateFlow(ExtensionCatalog())
    override val catalog: StateFlow<ExtensionCatalog> = _catalog.asStateFlow()

    init {
        scope.launch {
            ensureLoaded()
            try {
                refresh(force = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Startup refresh is best-effort.
            }
        }
    }

    /** Runs in the repository scope so closing the calling screen does not cancel halfway. */
    override suspend fun refresh(force: Boolean) {
        scope.async { refreshNow(force) }.await()
    }

    private suspend fun refreshNow(force: Boolean) {
        ensureLoaded()
        refreshMutex.withLock {
            val now = System.currentTimeMillis()
            val lastSync = store.lastSyncedAt()
            val isStale = now - lastSync >= STALE_WINDOW_MS
            if (!force && !isStale && manifests.isNotEmpty()) return

            publish(isSyncing = true)
            val targets = synchronized(lock) { snapshots.map { (id, snapshot) -> id to snapshot.url } }
            val results = fetchRepoTargets(targets, client, cache, bundled, context)
            synchronized(lock) {
                results.forEach { result ->
                    if (result.snapshot != null) snapshots[result.repoId] = result.snapshot
                    repoErrors[result.repoId] = result.error
                }
                rebuildManifests()
            }
            store.setLastSyncedAt(System.currentTimeMillis())
            seedDefaultExtensionInstalls(manifests, store)
            publish(isSyncing = false)
        }
    }

    override suspend fun addRepo(url: String): Result<ExtensionRepo> =
        scope.async {
            try {
                addRepoNow(url)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(RepoException(describeRepoFailure(context, error, R.string.st_could_not_add_repo)))
            }
        }.await()

    private suspend fun addRepoNow(url: String): Result<ExtensionRepo> {
        ensureLoaded()
        val existingIds = synchronized(lock) { snapshots.keys.toSet() }
        val (repoId, fetched) = fetchAndStoreCustomRepo(url, existingIds, client, cache, store, context)
            .getOrElse { return Result.failure(it) }
        val repo = synchronized(lock) {
            snapshots[repoId] = fetched
            repoErrors[repoId] = null
            rebuildManifests()
            toExtensionRepo(repoId, fetched, repoErrors[repoId])
        }
        // A pasted Stremio add-on is ready to use without a separate install step.
        seedDefaultExtensionInstalls(manifests, store)
        publish(isSyncing = false)
        return Result.success(repo)
    }

    override suspend fun removeRepo(repoId: String): Result<Unit> {
        ensureLoaded()
        if (repoId == BundledExtensionCatalog.OFFICIAL_REPO_ID) {
            return Result.failure(RepoException(context.getString(R.string.st_official_cannot_remove)))
        }
        store.removeCustomRepo(repoId)
        store.removeInstallsForRepo(repoId)
        cache.delete(repoId)
        synchronized(lock) {
            snapshots.remove(repoId)
            repoErrors.remove(repoId)
            rebuildManifests()
        }
        publish(isSyncing = false)
        return Result.success(Unit)
    }

    override fun install(key: String) {
        ensureLoaded()
        val manifest = manifestFor(key) ?: return
        if (!manifest.isSupported) return
        store.putInstall(
            key,
            InstallRecord(
                versionCode = manifest.versionCode,
                enabled = true,
                installedAt = System.currentTimeMillis()
            )
        )
        publish(isSyncing = _catalog.value.isSyncing)
    }

    override fun uninstall(key: String) {
        ensureLoaded()
        store.removeInstall(key)
        publish(isSyncing = _catalog.value.isSyncing)
    }

    override fun setEnabled(key: String, enabled: Boolean) {
        ensureLoaded()
        val record = store.installs()[key] ?: return
        store.putInstall(key, record.copy(enabled = enabled))
        publish(isSyncing = _catalog.value.isSyncing)
    }

    override fun update(key: String) {
        ensureLoaded()
        val manifest = manifestFor(key) ?: return
        val record = store.installs()[key] ?: return
        store.putInstall(key, record.copy(versionCode = manifest.versionCode))
        publish(isSyncing = _catalog.value.isSyncing)
    }

    override fun updateAll(): Int {
        ensureLoaded()
        val updates = collectBulkUpdates(manifests, store.installs())
        if (updates.isEmpty()) return 0
        store.putInstalls(updates)
        publish(isSyncing = _catalog.value.isSyncing)
        return updates.size
    }

    override fun activeExtensions(): List<MarketplaceExtension> {
        ensureLoaded()
        return _catalog.value.extensions.filter { it.isActive }
    }

    override fun setSourceOrder(keys: List<String>) {
        ensureLoaded()
        // Keep ranks for sources not in this list (uninstalled ones the user may reinstall).
        val rest = store.sourceOrder().filterNot { it in keys }
        store.setSourceOrder(keys + rest)
        publish(isSyncing = _catalog.value.isSyncing)
    }

    override fun recordOutcome(key: String, success: Boolean) {
        if (!loaded) return
        // Offload outcome writes from the stream resolution flow collector.
        scope.launch {
            store.recordOutcome(key, success)
            publish(isSyncing = _catalog.value.isSyncing)
        }
    }

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            snapshots.clear()
            snapshots.putAll(loadInitialSnapshots(cache, store, bundled))
            rebuildManifests()
            loaded = true
        }
        migrateLegacyExtensionInstalls(manifests, store)
        seedDefaultExtensionInstalls(manifests, store)
        publish(isSyncing = _catalog.value.isSyncing)
    }

    private fun rebuildManifests() {
        manifests = buildManifests(snapshots, parser)
    }

    private fun manifestFor(key: String): ExtensionManifest? = manifests.firstOrNull { it.key == key }

    private fun publish(isSyncing: Boolean) {
        val repos = synchronized(lock) {
            snapshots.map { (repoId, snapshot) -> toExtensionRepo(repoId, snapshot, repoErrors[repoId]) }
        }
        _catalog.value = buildExtensionCatalog(manifests, repos, store, isSyncing)
    }

    private companion object {
        const val STALE_WINDOW_MS = 6 * 60 * 60 * 1000L
    }
}
