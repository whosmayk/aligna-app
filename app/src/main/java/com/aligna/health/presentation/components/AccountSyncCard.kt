package com.aligna.health.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aligna.health.R
import com.aligna.health.data.repository.AccountSyncRepository
import com.aligna.health.presentation.theme.alignaTokens

@Composable
fun AccountSyncCard(status: AccountSyncRepository.SyncStatus, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        AccountSyncRepository.SyncStatus.CHECKING -> R.string.sync_checking to alignaTokens.dim
        AccountSyncRepository.SyncStatus.SYNCED -> R.string.sync_up_to_date to alignaTokens.ok
        AccountSyncRepository.SyncStatus.SYNCING -> R.string.sync_pending to alignaTokens.warn
        AccountSyncRepository.SyncStatus.OFFLINE -> R.string.sync_offline to alignaTokens.warn
        AccountSyncRepository.SyncStatus.OFFLINE_PENDING -> R.string.sync_offline_pending to alignaTokens.warn
        AccountSyncRepository.SyncStatus.ERROR -> R.string.sync_problem to MaterialTheme.colorScheme.error
    }
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.sync_title))
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium, color = color)
            Text(
                stringResource(R.string.sync_data_scope),
                style = MaterialTheme.typography.bodySmall,
                color = alignaTokens.dim,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
