package com.yujin.record.presentation.reviewdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.yujin.record.R
import com.yujin.record.domain.model.BackupState
import com.yujin.record.domain.usecase.BackupCoordinator
import com.yujin.record.domain.usecase.BackupTask
import com.yujin.record.domain.usecase.DeleteReviewUseCase
import com.yujin.record.domain.usecase.GetReviewByIdUseCase
import com.yujin.record.domain.usecase.ReviewResult
import com.yujin.record.navigation.RecordRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getReviewByIdUseCase: GetReviewByIdUseCase,
    private val deleteReviewUseCase: DeleteReviewUseCase,
    private val backupCoordinator: BackupCoordinator,
) : ViewModel() {
    private val reviewId: Long = savedStateHandle.toRoute<RecordRoute.ReviewDetail>().reviewId

    private val _uiState =
        MutableStateFlow<ReviewDetailScreenState>(ReviewDetailScreenState.Loading)
    val uiState: StateFlow<ReviewDetailScreenState> = _uiState

    // 백업 작업 중에는 수정·삭제 버튼을 비활성화한다. 상세 내용은 계속 볼 수 있다.
    val actionsEnabled: StateFlow<Boolean> = backupCoordinator.state
        .map { it == BackupState.Idle }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = isBackupIdle(),
        )

    private val _uiEvent = MutableSharedFlow<ReviewDetailUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    init {
        loadReview()
        reloadAfterImport()
    }

    /**
     * 가져오기는 DB를 통째로 바꾸고 백업의 id를 그대로 쓴다.
     * 화면이 이전 내용을 계속 보여주면 같은 id의 다른 리뷰를 수정·삭제할 수 있으므로 다시 읽는다.
     */
    private fun reloadAfterImport() = viewModelScope.launch {
        // 실패한 가져오기도 DB를 바꾼 뒤 실패했을 수 있으므로 결과와 상관없이 다시 읽는다.
        backupCoordinator.results
            .filter { it.task == BackupTask.Import }
            .collect { loadReview() }
    }

    private fun isBackupIdle() = backupCoordinator.state.value == BackupState.Idle

    private fun loadReview() {
        _uiState.value = ReviewDetailScreenState.Loading

        viewModelScope.launch {
            when (val result = getReviewByIdUseCase(reviewId)) {
                is ReviewResult.Success -> {
                    _uiState.value = ReviewDetailScreenState.Success(result.data.toUiState())
                }

                ReviewResult.Error -> {
                    _uiState.value = ReviewDetailScreenState.NotFound
                }
            }
        }
    }

    fun onAction(action: ReviewDetailUiAction) {
        when (action) {
            ReviewDetailUiAction.BackClicked -> backStack()
            ReviewDetailUiAction.EditClicked -> editReview()
            ReviewDetailUiAction.DeleteClicked -> deleteReview()
        }
    }

    private fun backStack() = viewModelScope.launch {
        _uiEvent.emit(ReviewDetailUiEvent.NavigateToBack)
    }

    private fun editReview() = viewModelScope.launch {
        if (!isBackupIdle()) return@launch
        _uiEvent.emit(ReviewDetailUiEvent.NavigateToForm(reviewId))
    }

    private fun deleteReview() = viewModelScope.launch {
        if (!isBackupIdle()) return@launch
        when (deleteReviewUseCase(reviewId)) {
            is ReviewResult.Success -> _uiEvent.emit(ReviewDetailUiEvent.NavigateToHome)
            ReviewResult.Error -> {
                _uiEvent.emit(ReviewDetailUiEvent.ShowSnackbar(R.string.msg_review_delete_failed))
            }
        }
    }
}
