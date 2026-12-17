package com.yujin.record.presentation.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.trace
import com.yujin.record.R
import com.yujin.record.ui.preview.DefaultScreenPreviews
import com.yujin.record.ui.theme.Dimens
import com.yujin.record.ui.theme.RecordTheme

// TMDB 약관상 TMDB 로고는 앱 로고보다 덜 눈에 띄어야 해서 앱 아이콘을 훨씬 크게 둔다.
private val AppIconSize = 72.dp
private val TmdbLogoHeight = 16.dp
private const val AdaptiveIconScale = 1.3f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    versionName: String,
    onAction: (AboutUiAction) -> Unit,
) = trace("AboutScreen") {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_about),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(AboutUiAction.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_navigate_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            AppInfo(versionName = versionName)

            HorizontalDivider()

            Text(
                text = stringResource(R.string.about_section_data_source),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = Dimens.screenPadding,
                ),
            )

            TmdbAttribution(onClick = { onAction(AboutUiAction.TmdbClicked) })
        }
    }
}

@Composable
private fun AppInfo(versionName: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
    ) {
        AppIcon()

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )

        Text(
            text = stringResource(R.string.about_version, versionName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// R.mipmap.ic_launcher는 adaptive-icon이라 painterResource에 넘기면 크래시가 난다.
// 그래서 같은 배경·전경 벡터를 직접 겹쳐 그린다. 런처처럼 가장자리를 잘라내도록 키우되, 1.5배(108/72)는 글자가 테두리에 닿아서 1.3배로 둔다.
@Composable
private fun AppIcon() {
    Box(
        modifier = Modifier
            .size(AppIconSize)
            .clip(RoundedCornerShape(Dimens.cornerSize)),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().scale(AdaptiveIconScale),
        )
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().scale(AdaptiveIconScale),
        )
    }
}

@Composable
private fun TmdbAttribution(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(Dimens.screenPadding),
    ) {
        // 약관상 로고의 색·비율을 바꾸면 안 되므로 tint 없이 원본 비율로 높이만 맞춘다.
        Image(
            painter = painterResource(R.drawable.ic_tmdb_logo),
            contentDescription = stringResource(R.string.content_desc_tmdb_logo),
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(TmdbLogoHeight),
        )

        Spacer(modifier = Modifier.height(Dimens.cardBetweenPadding))

        Text(
            text = stringResource(R.string.about_tmdb_attribution),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@DefaultScreenPreviews
@Composable
private fun AboutScreenPreview() {
    RecordTheme {
        AboutScreen(
            versionName = "1.0.0",
            onAction = {},
        )
    }
}
