package com.yujin.record.domain.model

/**
 * 앱 전체에서 공유하는 백업 작업 상태. [Idle]이 아니면 리뷰 작성·수정·삭제를 막는다.
 */
enum class BackupState {
    Idle,
    Exporting,
    Importing,
}
