package com.scamshield.india.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.scamshield.india.data.repository.ScamRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

// ══════════════════════════════════════════════════════════════════
//  DATA RETENTION WORKER
//  Runs daily to purge old transcripts per DPDP Act compliance
// ══════════════════════════════════════════════════════════════════
@HiltWorker
class DataRetentionWorker @AssistedInject constructor(
    @Assisted context  : Context,
    @Assisted params   : WorkerParameters,
    private val repo   : ScamRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val retentionDays = inputData.getInt(KEY_RETENTION_DAYS, 30)
        return try {
            repo.purgeOldTranscripts(retentionDays)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_RETENTION_DAYS = "retention_days"
        const val WORK_NAME = "DataRetentionWorker"

        fun schedule(context: Context, retentionDays: Int = 30) {
            val data = workDataOf(KEY_RETENTION_DAYS to retentionDays)
            val request = PeriodicWorkRequestBuilder<DataRetentionWorker>(1, TimeUnit.DAYS)
                .setInputData(data)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
