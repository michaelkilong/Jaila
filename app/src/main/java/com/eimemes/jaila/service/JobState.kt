package com.eimemes.jaila.service

import com.eimemes.jaila.data.LibraryEntry
import kotlinx.coroutines.flow.MutableStateFlow

sealed interface JobState {
    data object Idle : JobState
    data class Running(val title: String, val stage: String, val progress: Float, val accelerator: String?) : JobState
    data class Done(val entry: LibraryEntry) : JobState
    data class Failed(val message: String) : JobState
}

/** Process-wide job state shared by the foreground service and the UI. */
object JobRepository {
    val state = MutableStateFlow<JobState>(JobState.Idle)

    @Volatile
    var cancelRequested = false
}
