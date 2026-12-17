package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.BackupInProgressException
import com.yujin.record.fake.FakeBackupRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class ExportBackupUseCaseTest {

    private val repository = FakeBackupRepository()
    private val exportBackup = ExportBackupUseCase(repository)

    @Test
    fun `내보내기에 성공하면 Success를 돌려준다`() = runTest {
        val result = exportBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.Success)
        assertThat(repository.exportCalls).containsExactly("content://backup.zip")
    }

    @Test
    fun `다른 백업 작업이 진행 중이면 AlreadyRunning을 돌려준다`() = runTest {
        repository.error = BackupInProgressException()

        val result = exportBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.AlreadyRunning)
    }

    @Test
    fun `내보내기 중 예외가 나면 Failed를 돌려준다`() = runTest {
        repository.error = IOException("disk full")

        val result = exportBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.Failed)
    }

    @Test
    fun `CancellationException은 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val result = runCatching { exportBackup("content://backup.zip") }

        assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }
}
