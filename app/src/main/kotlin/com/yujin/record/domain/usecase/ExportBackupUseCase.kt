package com.yujin.record.domain.usecase

import com.yujin.record.domain.model.BackupInProgressException
import com.yujin.record.domain.repository.BackupRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class ExportBackupUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(destinationUri: String): BackupResult = try {
        backupRepository.exportTo(destinationUri)
        BackupResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: BackupInProgressException) {
        BackupResult.AlreadyRunning
    } catch (e: Exception) {
        BackupResult.Failed
    }
}
