package com.example.wasaeti.ui.screens.common

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wasaeti.domain.models.HomeSummary
import com.example.wasaeti.domain.usecases.ObserveHomeSummaryUseCase
import com.example.wasaeti.domain.usecases.RefreshMediaCountsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The file counts shown at the top of the videos tab. They are read once and then kept
 * up to date by a MediaStore observer with a short debounce, instead of running a
 * counting query every time a screen appears.
 */
@HiltViewModel
class MediaCountsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    observeHomeSummary: ObserveHomeSummaryUseCase,
    private val refreshMediaCounts: RefreshMediaCountsUseCase,
    private val mediaChanges: com.example.wasaeti.data.media.MediaChangeNotifier,
) : ViewModel() {

    /** How many screens are collecting the summary right now. */
    private val watchers = java.util.concurrent.atomic.AtomicInteger(0)

    val summary: StateFlow<HomeSummary> = observeHomeSummary()
        .onStart { watchers.incrementAndGet() }
        .onCompletion { watchers.decrementAndGet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeSummary.Empty,
        )

    private var pendingRefresh: Job? = null

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            scheduleRefresh()
        }
    }

    init {
        refresh()
        // The notifier already watches the library; a second observer here doubled the work.
        viewModelScope.launch {
            mediaChanges.changes.collect { scheduleRefresh() }
        }
    }

    fun refresh() {
        viewModelScope.launch { runRefresh() }
    }

    /**
     * Counting before the permission is granted throws inside the provider, which took the
     * app down on first launch. A refused read now simply leaves the counts at zero until
     * the permission arrives.
     */
    private suspend fun runRefresh() {
        runCatching { refreshMediaCounts() }
    }

    private fun scheduleRefresh() {
        // A media change can arrive while he is in the vault, the player or another section.
        // Counting the whole library then is work nobody is looking at, so it only happens
        // while a screen is actually collecting the summary.
        if (watchers.get() == 0) return
        pendingRefresh?.cancel()
        pendingRefresh = viewModelScope.launch {
            delay(800)
            runRefresh()
        }
    }


}
