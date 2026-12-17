package com.yujin.record.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.model.InvalidBackupException
import com.yujin.record.fake.FakeBackupRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BackupCoordinatorTest {

    private val repository = FakeBackupRepository()

    private fun TestScope.createCoordinator(scope: CoroutineScope = backgroundScope) =
        BackupCoordinator(
            scope = scope,
            backupRepository = repository,
            exportBackup = ExportBackupUseCase(repository),
            importBackup = ImportBackupUseCase(repository),
        )

    private fun TestScope.collectResults(coordinator: BackupCoordinator): List<BackupTaskResult> {
        val results = mutableListOf<BackupTaskResult>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            coordinator.results.collect { results += it }
        }
        return results
    }

    @Test
    fun `내보내기를 시작하면 결과를 작업 종류와 함께 알린다`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        coordinator.startExport("content://backup.zip")
        runCurrent()

        assertThat(repository.exportCalls).containsExactly("content://backup.zip")
        assertThat(results).containsExactly(
            BackupTaskResult(BackupTask.Export, BackupResult.Success)
        )
    }

    @Test
    fun `가져오기 결과도 실패 종류와 함께 알린다`() = runTest {
        repository.error = InvalidBackupException("backup.json not found")
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        coordinator.startImport("content://backup.zip")
        runCurrent()

        assertThat(results).containsExactly(
            BackupTaskResult(BackupTask.Import, BackupResult.InvalidFile)
        )
    }

    @Test
    fun `작업을 시작한 쪽의 scope가 취소돼도 작업은 끝까지 실행된다`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        // 화면(ViewModel) scope에서 시작하고 바로 화면을 나가는 경우
        val screenScope = CoroutineScope(Job() + UnconfinedTestDispatcher(testScheduler))
        screenScope.launch { coordinator.startImport("content://backup.zip") }
        // 작업은 앱 scope에 예약만 된 상태에서 화면 scope가 취소된다.
        screenScope.cancel()
        assertThat(repository.importCalls).isEmpty()

        runCurrent()

        assertThat(repository.importCalls).containsExactly("content://backup.zip")
        assertThat(results).hasSize(1)
    }

    @Test
    fun `상태는 저장소의 백업 상태를 그대로 보여준다`() = runTest {
        val coordinator = createCoordinator()

        repository.backupState.value = BackupState.Importing

        assertThat(coordinator.state.value).isEqualTo(BackupState.Importing)
    }
}
