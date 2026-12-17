package com.yujin.record.domain.model

/**
 * 백업 파일의 형식이 잘못되었거나 지원하지 않는 버전일 때 던진다.
 */
class InvalidBackupException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
