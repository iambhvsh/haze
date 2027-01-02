package `in`.iambhvsh.haze.presentation.player

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.data.local.entity.CustomListItemEntity
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.data.remote.model.AnimeDetailsDto
import kotlinx.coroutines.launch

internal fun PlayerViewModel.toggleSavedImpl() {
    val details = _mediaDetails.value ?: return
    viewModelScope.launch {
        if (isSaved.value) {
            watchLaterRepository.removeFromWatchLaterById(details.id)
        } else {
            watchLaterRepository.addToWatchLater(
                WatchLaterEntity(
                    id = details.id,
                    title = details.name,
                    posterPath = details.posterPath,
                    mediaType = _mediaType.value,
                    voteAverage = details.voteAverage
                )
            )
        }
    }
}

internal fun PlayerViewModel.setInListImpl(listId: Long, add: Boolean) {
    val details = _mediaDetails.value ?: return
    viewModelScope.launch {
        if (add) {
            listRepository.add(details.asListItem(_mediaType.value, listId))
        } else {
            listRepository.remove(listId, _mediaType.value, details.id)
        }
    }
}

internal fun PlayerViewModel.createListWithTitleImpl(name: String) {
    val details = _mediaDetails.value ?: return
    if (name.isBlank()) return
    viewModelScope.launch {
        val listId = listRepository.create(name)
        listRepository.add(details.asListItem(_mediaType.value, listId))
    }
}

private fun AnimeDetailsDto.asListItem(mediaType: String, listId: Long) = CustomListItemEntity(
    listId = listId,
    tmdbId = id,
    mediaType = mediaType,
    title = name,
    posterPath = posterPath,
    voteAverage = voteAverage
)
