package com.yujin.record.fake

import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.repository.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeBackupRepository : BackupRepository {

    override val backupState = MutableStateFlow(BackupState.Idle)

    var error: Throwable? = null

    val exportCalls = mutableListOf<String>()
    val importCalls = mutableListOf<String>()

    override suspend fun exportTo(destinationUri: String) {
        error?.let { throw it }
        exportCalls += destinationUri
    }

    override suspend fun importFrom(sourceUri: String) {
        error?.let { throw it }
        importCalls += sourceUri
    }
}
