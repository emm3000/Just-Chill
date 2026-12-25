package com.emm.justchill.core.lifecycle

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

// ADR 009: the backup orchestrator triggers on this edge because backgrounding is when a snapshot
// is cheap — nothing on screen still needs the CPU or the network at that moment.
fun backgroundEvents(): Flow<Unit> = processLifecycleEvents(Lifecycle.Event.ON_STOP)

fun resumeEvents(): Flow<Unit> = processLifecycleEvents(Lifecycle.Event.ON_RESUME)

fun isInForeground(): Flow<Boolean> = processLifecycleEvents().mapNotNull { event ->
    when (event) {
        Lifecycle.Event.ON_START -> true
        Lifecycle.Event.ON_STOP -> false
        else -> null
    }
}

private fun processLifecycleEvents(edge: Lifecycle.Event): Flow<Unit> =
    processLifecycleEvents().filter { it == edge }.map { }

// flowOn(Main): LifecycleRegistry enforces main-thread addObserver/removeObserver, but the
// orchestrator collects these flows on its Dispatchers.Default application scope.
private fun processLifecycleEvents(): Flow<Lifecycle.Event> = callbackFlow {
    val observer = LifecycleEventObserver { _, event -> trySend(event) }
    val lifecycle: Lifecycle = ProcessLifecycleOwner.get().lifecycle
    lifecycle.addObserver(observer)
    awaitClose { lifecycle.removeObserver(observer) }
}.flowOn(Dispatchers.Main.immediate)
