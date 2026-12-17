package com.yujin.record.domain.usecase

import com.yujin.record.di.ApplicationScope
import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.repository.BackupRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 내보내기·가져오기를 화면과 상관없이 앱 단위 scope에서 실행한다.
 * 화면을 나가도 작업은 끝까지 진행되고, 진행 상태는 [state]로 어디서든 볼 수 있다.
 */
@Singleton
class BackupCoordinator @Inject constructor(
    @param:ApplicationScope private val scope: CoroutineScope,
    backupRepository: BackupRepository,
    private val exportBackup: ExportBackupUseCase,
    private val importBackup: ImportBackupUseCase,
) {
    val state: StateFlow<BackupState> = backupRepository.backupState

    // 끝난 작업의 결과. 결과가 나온 시점에 구독 중인 화면만 받는다.
    private val _results = MutableSharedFlow<BackupTaskResult>(extraBufferCapacity = 1)
    val results: SharedFlow<BackupTaskResult> = _results.asSharedFlow()

    fun startExport(destinationUri: String) = start(BackupTask.Export) {
        exportBackup(destinationUri)
    }

    fun startImport(sourceUri: String) = start(BackupTask.Import) {
        importBackup(sourceUri)
    }

    private fun start(task: BackupTask, block: suspend () -> BackupResult) {
        scope.launch {
            _results.emit(BackupTaskResult(task, block()))
        }
    }
}

enum class BackupTask { Export, Import }

data class BackupTaskResult(val task: BackupTask, val result: BackupResult)
