package com.marufallammahim.thoughtsdrafts.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Supplies execution contexts without coupling repositories to Android APIs. */
interface DispatcherProvider {
    val io: CoroutineDispatcher
}

object DefaultDispatcherProvider : DispatcherProvider {
    override val io: CoroutineDispatcher = Dispatchers.IO
}
