package com.yujin.record.domain.usecase

sealed interface BackupResult {
    data object Success : BackupResult
    data object InvalidFile : BackupResult
    data object Failed : BackupResult
}
