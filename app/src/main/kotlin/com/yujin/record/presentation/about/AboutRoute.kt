package com.yujin.record.presentation.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import com.yujin.record.BuildConfig

// TMDB FAQ가 링크 대상을 이 주소로 지정한다.
private const val TMDB_URL = "https://www.themoviedb.org"

// 상태도 비동기 작업도 없는 화면이라 ViewModel 없이 Route에서 액션을 바로 처리한다.
@Composable
fun AboutRoute(
    onBackClick: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current

    AboutScreen(
        versionName = BuildConfig.VERSION_NAME,
        onAction = { action ->
            when (action) {
                AboutUiAction.BackClicked -> onBackClick()
                AboutUiAction.TmdbClicked -> uriHandler.openUri(TMDB_URL)
            }
        },
    )
}
