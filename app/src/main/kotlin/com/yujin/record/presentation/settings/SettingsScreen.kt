package com.yujin.record.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.trace
import com.yujin.record.R
import com.yujin.record.ui.preview.DefaultScreenPreviews
import com.yujin.record.ui.theme.Dimens
import com.yujin.record.ui.theme.RecordTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
) = trace("SettingsScreen") {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(SettingsUiAction.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_navigate_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isProcessing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Text(
                text = stringResource(R.string.settings_section_backup),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = Dimens.screenPadding,
                ),
            )

            Text(
                text = stringResource(R.string.settings_backup_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = 4.dp,
                    bottom = Dimens.cardBetweenPadding,
                ),
            )

            SettingsItem(
                icon = Icons.Outlined.FileUpload,
                title = stringResource(R.string.settings_export_title),
                description = stringResource(R.string.settings_export_desc),
                enabled = !uiState.isProcessing,
                onClick = { onAction(SettingsUiAction.ExportClicked) },
            )

            SettingsItem(
                icon = Icons.Outlined.FileDownload,
                title = stringResource(R.string.settings_import_title),
                description = stringResource(R.string.settings_import_desc),
                enabled = !uiState.isProcessing,
                onClick = { onAction(SettingsUiAction.ImportClicked) },
            )

            HorizontalDivider(modifier = Modifier.padding(top = Dimens.cardBetweenPadding))

            Text(
                text = stringResource(R.string.settings_section_about),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = Dimens.screenPadding,
                    bottom = Dimens.cardBetweenPadding,
                ),
            )

            SettingsItem(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.settings_about_title),
                description = stringResource(R.string.settings_about_desc),
                enabled = true,
                onClick = { onAction(SettingsUiAction.AboutClicked) },
                trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            )
        }
    }

    if (uiState.showImportConfirmDialog) {
        ImportConfirmDialog(
            onConfirm = { onAction(SettingsUiAction.ImportConfirmed) },
            onDismiss = { onAction(SettingsUiAction.ImportDismissed) },
        )
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    trailingIcon: ImageVector? = null,
) {
    ListItem(
        headlineContent = { Text(text = title) },
        supportingContent = { Text(text = description) },
        leadingContent = { Icon(imageVector = icon, contentDescription = null) },
        trailingContent = trailingIcon?.let {
            { Icon(imageVector = it, contentDescription = null) }
        },
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    )
}

@Composable
private fun ImportConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.dialog_import_title)) },
        text = { Text(text = stringResource(R.string.dialog_import_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.dialog_import_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@DefaultScreenPreviews
@Composable
private fun SettingsScreenPreview() {
    RecordTheme {
        SettingsScreen(
            uiState = SettingsUiState(),
            onAction = {},
            snackbarHostState = SnackbarHostState(),
        )
    }
}
