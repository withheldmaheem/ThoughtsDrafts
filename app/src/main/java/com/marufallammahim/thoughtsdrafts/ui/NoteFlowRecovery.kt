package com.marufallammahim.thoughtsdrafts.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

internal fun <T> Flow<List<T>>.recoverNotesFlow(
    onFailure: (Throwable) -> Unit
): Flow<List<T>> = catch { error ->
    if (error is CancellationException) throw error
    onFailure(error)
    emit(emptyList())
}
