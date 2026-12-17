package com.yujin.record.domain.model

/**
 * 백업 작업이 진행 중이라 요청한 작업(다른 백업, 리뷰 쓰기)을 할 수 없을 때 던진다.
 */
class BackupInProgressException : IllegalStateException("Backup task is in progress")
