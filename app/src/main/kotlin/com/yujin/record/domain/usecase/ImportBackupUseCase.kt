package com.yujin.record.domain.usecase

import com.yujin.record.domain.model.BackupInProgressException
import com.yujin.record.domain.model.InvalidBackupException
import com.yujin.record.domain.repository.BackupRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class ImportBackupUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(sourceUri: String): BackupResult = try {
        backupRepository.importFrom(sourceUri)
        BackupResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: BackupInProgressException) {
        BackupResult.AlreadyRunning
    } catch (e: InvalidBackupException) {
        BackupResult.InvalidFile
    } catch (e: Exception) {
        BackupResult.Failed
    }
}
