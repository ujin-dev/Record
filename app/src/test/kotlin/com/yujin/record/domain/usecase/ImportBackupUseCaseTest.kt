package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.BackupInProgressException
import com.yujin.record.domain.model.InvalidBackupException
import com.yujin.record.fake.FakeBackupRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class ImportBackupUseCaseTest {

    private val repository = FakeBackupRepository()
    private val importBackup = ImportBackupUseCase(repository)

    @Test
    fun `가져오기에 성공하면 Success를 돌려준다`() = runTest {
        val result = importBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.Success)
        assertThat(repository.importCalls).containsExactly("content://backup.zip")
    }

    @Test
    fun `백업 파일 형식이 잘못되면 InvalidFile을 돌려준다`() = runTest {
        repository.error = InvalidBackupException("backup.json not found")

        val result = importBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.InvalidFile)
    }

    @Test
    fun `다른 백업 작업이 진행 중이면 AlreadyRunning을 돌려준다`() = runTest {
        repository.error = BackupInProgressException()

        val result = importBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.AlreadyRunning)
    }

    @Test
    fun `그 밖의 예외가 나면 Failed를 돌려준다`() = runTest {
        repository.error = IOException("cannot open")

        val result = importBackup("content://backup.zip")

        assertThat(result).isEqualTo(BackupResult.Failed)
    }

    @Test
    fun `CancellationException은 다시 던진다`() = runTest {
        repository.error = CancellationException("cancelled")

        val result = runCatching { importBackup("content://backup.zip") }

        assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
    }
}
