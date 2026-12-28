package app.ourhome

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters

/** Android runs this when the phone is online, even if the app was closed or the phone restarted. */
class SendChanges(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val synchroniser = (applicationContext as HomeApplication).dependencies.synchroniser
        return if (synchroniser == null || synchroniser.sync()) Result.success() else Result.retry()
    }

    companion object {
        const val NAME = "send-changes"

        /** One is enough for the whole queue, so it takes the place of the one that was waiting. */
        fun schedule(context: Context) {
            val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val request = OneTimeWorkRequestBuilder<SendChanges>().setConstraints(online).build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
