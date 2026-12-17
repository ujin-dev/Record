package com.yujin.record.data.backup

import com.yujin.record.domain.model.BackupInProgressException
import com.yujin.record.domain.model.BackupState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 백업 작업과 리뷰 쓰기가 DB·이미지 폴더를 동시에 바꾸지 않도록 막는다.
 *
 * - 백업 작업은 한 번에 하나만 실행되고, 진행 중인 리뷰 쓰기가 끝날 때까지 기다린 뒤 시작한다.
 * - 리뷰 쓰기는 백업 작업 중이면 기다리지 않고 [BackupInProgressException]으로 거절한다.
 */
@Singleton
class BackupLock @Inject constructor() {

    private val mutex = Mutex()

    private val _state = MutableStateFlow(BackupState.Idle)
    val state: StateFlow<BackupState> = _state.asStateFlow()

    // 백업이 시작될 때마다 1씩 오른다. 리뷰 쓰기가 잠금을 기다리는 사이 백업이 지나갔는지 확인하는 데 쓴다.
    @Volatile
    private var backupCount = 0L

    suspend fun <T> runBackup(task: BackupState, block: suspend () -> T): T {
        require(task != BackupState.Idle) { "task must not be Idle" }
        // 상태를 먼저 바꿔서 화면이 바로 막히고, 새 리뷰 쓰기도 바로 거절되게 한다.
        if (!_state.compareAndSet(BackupState.Idle, task)) throw BackupInProgressException()
        backupCount++
        try {
            return mutex.withLock { block() }
        } finally {
            _state.value = BackupState.Idle
        }
    }

    suspend fun <T> runReviewWrite(block: suspend () -> T): T {
        ensureIdle()
        val countBeforeWait = backupCount
        return mutex.withLock {
            // 잠금을 기다리는 사이 백업이 시작됐거나 끝났다면 데이터가 바뀌었을 수 있으므로 거절한다.
            ensureIdle()
            if (backupCount != countBeforeWait) throw BackupInProgressException()
            block()
        }
    }

    private fun ensureIdle() {
        if (_state.value != BackupState.Idle) throw BackupInProgressException()
    }
}
