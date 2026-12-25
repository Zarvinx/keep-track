package com.zarvinx.keep_track.services

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun interface BackgroundTask<R> {
    suspend fun call(): R
}

/**
 * Helper class for executing background tasks using Kotlin coroutines.
 * Replaces the deprecated android.os.AsyncTask.
 */
class AsyncTask {
    /**
     * Execute a callable task on the IO dispatcher.
     * @param callable The task to execute
     * @param onSuccess Optional callback invoked on the main thread after success.
     * @param onError Optional callback invoked on the main thread if execution fails.
     */
    fun <R> executeAsync(
        callable: BackgroundTask<R>,
        onSuccess: ((R) -> Unit)? = null,
        onError: ((Throwable) -> Unit)? = null
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = callable.call()
                if (onSuccess != null) {
                    withContext(Dispatchers.Main) {
                        onSuccess(result)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Background task failed: ${callable.javaClass.simpleName}", e)
                if (onError != null) {
                    withContext(Dispatchers.Main) {
                        onError(e)
                    }
                }
            }
        }
    }

    companion object {
        private val TAG = AsyncTask::class.java.name
    }
}
