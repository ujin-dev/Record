package com.yujin.record.fake

import com.yujin.record.domain.repository.BackupRepository

class FakeBackupRepository : BackupRepository {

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
