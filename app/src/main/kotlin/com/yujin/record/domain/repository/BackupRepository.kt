package com.yujin.record.domain.repository

import com.yujin.record.domain.model.BackupState
import kotlinx.coroutines.flow.StateFlow

interface BackupRepository {
    /**
     * 진행 중인 백업 작업. 작업은 한 번에 하나만 실행되고,
     * 이미 진행 중이면 [exportTo] / [importFrom]이
     * [com.yujin.record.domain.model.BackupInProgressException]을 던진다.
     */
    val backupState: StateFlow<BackupState>

    /**
     * 모든 리뷰와 이미지를 [destinationUri]에 백업 파일로 쓴다.
     */
    suspend fun exportTo(destinationUri: String)

    /**
     * [sourceUri]의 백업 파일로 기존 데이터를 모두 교체한다.
     * 백업 파일 형식이 잘못되면 [com.yujin.record.domain.model.InvalidBackupException]을 던지고,
     * 이때 기존 데이터는 바뀌지 않는다.
     */
    suspend fun importFrom(sourceUri: String)
}
