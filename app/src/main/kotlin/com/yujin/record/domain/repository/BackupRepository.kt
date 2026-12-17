package com.yujin.record.domain.repository

interface BackupRepository {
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
