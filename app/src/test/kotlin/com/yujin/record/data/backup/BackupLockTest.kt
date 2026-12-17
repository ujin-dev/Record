package com.yujin.record.data.backup

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.BackupInProgressException
import com.yujin.record.domain.model.BackupState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BackupLockTest {

    private val lock = BackupLock()

    @Test
    fun `백업 작업 중에는 상태가 작업 종류이고 끝나면 Idle로 돌아온다`() = runTest {
        val release = CompletableDeferred<Unit>()
        val job = launch { lock.runBackup(BackupState.Importing) { release.await() } }
        runCurrent()

        assertThat(lock.state.value).isEqualTo(BackupState.Importing)

        release.complete(Unit)
        job.join()

        assertThat(lock.state.value).isEqualTo(BackupState.Idle)
    }

    @Test
    fun `백업 작업이 실패해도 상태는 Idle로 돌아온다`() = runTest {
        val result = runCatching {
            lock.runBackup(BackupState.Exporting) { throw IllegalStateException("fail") }
        }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalStateException::class.java)
        assertThat(lock.state.value).isEqualTo(BackupState.Idle)
    }

    @Test
    fun `백업 작업 중에 다른 백업 작업을 시작하면 BackupInProgressException을 던진다`() = runTest {
        val release = CompletableDeferred<Unit>()
        val job = launch { lock.runBackup(BackupState.Exporting) { release.await() } }
        runCurrent()

        val result = runCatching { lock.runBackup(BackupState.Importing) { } }

        assertThat(result.exceptionOrNull()).isInstanceOf(BackupInProgressException::class.java)
        assertThat(lock.state.value).isEqualTo(BackupState.Exporting)

        release.complete(Unit)
        job.join()
    }

    @Test
    fun `백업 작업 중에 리뷰를 쓰면 기다리지 않고 BackupInProgressException을 던진다`() = runTest {
        val release = CompletableDeferred<Unit>()
        val job = launch { lock.runBackup(BackupState.Exporting) { release.await() } }
        runCurrent()

        var written = false
        val result = runCatching { lock.runReviewWrite { written = true } }

        assertThat(result.exceptionOrNull()).isInstanceOf(BackupInProgressException::class.java)
        assertThat(written).isFalse()

        release.complete(Unit)
        job.join()
    }

    @Test
    fun `백업 작업이 없으면 리뷰 쓰기를 실행한다`() = runTest {
        val result = lock.runReviewWrite { 42L }

        assertThat(result).isEqualTo(42L)
    }

    @Test
    fun `백업 작업은 진행 중인 리뷰 쓰기가 끝난 뒤에 시작한다`() = runTest {
        val events = mutableListOf<String>()
        val releaseWrite = CompletableDeferred<Unit>()

        val write = launch {
            lock.runReviewWrite {
                events += "write start"
                releaseWrite.await()
                events += "write end"
            }
        }
        runCurrent()
        val backup = launch { lock.runBackup(BackupState.Importing) { events += "backup" } }
        runCurrent()

        // 상태는 바로 바뀌어서 화면은 막히지만, 백업 본 작업은 아직 시작하지 않았다.
        assertThat(lock.state.value).isEqualTo(BackupState.Importing)
        assertThat(events).containsExactly("write start")

        releaseWrite.complete(Unit)
        write.join()
        backup.join()

        assertThat(events).containsExactly("write start", "write end", "backup").inOrder()
    }

    @Test
    fun `잠금을 기다리던 리뷰 쓰기는 그사이 백업이 시작되면 거절된다`() = runTest {
        val releaseFirstWrite = CompletableDeferred<Unit>()
        val firstWrite = launch { lock.runReviewWrite { releaseFirstWrite.await() } }
        runCurrent()

        // 백업 시작 전에 상태 확인을 통과하고 잠금을 기다리는 리뷰 쓰기
        var secondWritten = false
        val secondWrite = async { runCatching { lock.runReviewWrite { secondWritten = true } } }
        runCurrent()

        val backup = launch { lock.runBackup(BackupState.Importing) { } }
        runCurrent()

        releaseFirstWrite.complete(Unit)
        firstWrite.join()
        backup.join()

        assertThat(secondWrite.await().exceptionOrNull())
            .isInstanceOf(BackupInProgressException::class.java)
        assertThat(secondWritten).isFalse()
    }
}
