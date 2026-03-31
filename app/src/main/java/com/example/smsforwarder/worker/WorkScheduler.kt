package com.example.smsforwarder.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object WorkScheduler {
    fun scheduleForward(context: Context, fingerprint: String) {
        enqueue(context, fingerprint, ExistingWorkPolicy.KEEP)
    }

    fun forceRescheduleForward(context: Context, fingerprint: String) {
        enqueue(context, fingerprint, ExistingWorkPolicy.REPLACE)
    }

    private fun enqueue(context: Context, fingerprint: String, policy: ExistingWorkPolicy) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<ForwardWorker>()
            .setInputData(workDataOf(ForwardWorker.KEY_FINGERPRINT to fingerprint))
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                30,
                TimeUnit.SECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "forward-$fingerprint",
            policy,
            request
        )
    }
}
