// Settings sub-screens: Hidden apps (A–Z list), Search sources toggles, and Web search engine picker.
// Ayarlar alt ekranları: Gizli uygulamalar (A–Z liste), Arama kaynakları anahtarları ve Web arama motoru seçici.
package com.shurai.ruby.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.SettingsEvent
import com.shurai.ruby.feature.settings.vm.SettingsViewModel
import org.koin.androidx.compose.koinViewModel

/**
 * A–Z list of every installed app with icon, name and switch to hide from drawer and search.
 * Uses LazyColumn with grouped card corners so large app lists scroll smoothly at 120 Hz.
 *
 * Çekmeceden ve aramadan gizlemek için tüm kurulu uygulamaların A–Z listesi (simge + ad + anahtar).
 * Büyük listelerin 120 Hz'de akıcı kayması için gruplu kart köşeli LazyColumn kullanır.
 */
@Composable
fun HiddenAppsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_hidden_apps),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = 24.dp + navBottom,
            ),
        ) {
            itemsIndexed(
                items = state.allApps,
                key = { _, entry -> entry.key.id },
                contentType = { _, _ -> "hidden_app_row" },
            ) { index, entry ->
                val isFirst = index == 0
                val isLast = index == state.allApps.lastIndex
                val shape = RoundedCornerShape(
                    topStart = if (isFirst) 24.dp else 0.dp,
                    topEnd = if (isFirst) 24.dp else 0.dp,
                    bottomStart = if (isLast) 24.dp else 0.dp,
                    bottomEnd = if (isLast) 24.dp else 0.dp,
                )
                val isHidden = entry.key.id in state.settings.hiddenApps

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.yuzey2),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(role = Role.Switch) {
                                viewModel.onEvent(SettingsEvent.SetAppHidden(entry.key.id, !isHidden))
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIconBadge(
                            key = entry.key,
                            themed = state.settings.themedIcons,
                            size = 40.dp,
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = entry.label,
                            fontSize = 16.sp,
                            color = colors.yazi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        RubySwitch(
                            checked = isHidden,
                            onCheckedChange = { checked ->
                                viewModel.onEvent(SettingsEvent.SetAppHidden(entry.key.id, checked))
                            },
                        )
                    }
                    if (!isLast) {
                        SettingsRowDivider()
                    }
                }
            }
        }
    }
}

/**
 * Toggles for each unified search provider. "Apps" is locked on so search is always useful.
 * Birleşik arama sağlayıcıları için anahtarlar. "Uygulamalar" her zaman açık kalır.
 */
@Composable
fun SearchSourcesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_search_sources),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            SettingsGroupCard {
                SearchProviderIds.ALL.forEachIndexed { index, providerId ->
                    val isApps = providerId == SearchProviderIds.APPS
                    val enabled = isApps || providerId !in state.settings.disabledSearchProviders
                    SettingsRow(
                        icon = null,
                        title = stringResource(searchProviderLabelRes(providerId)),
                        subtitle = if (isApps) stringResource(R.string.settings_search_source_apps_always_on) else null,
                        role = Role.Switch,
                        onClick = if (isApps) {
                            null
                        } else {
                            { viewModel.onEvent(SettingsEvent.SetSearchProviderEnabled(providerId, !enabled)) }
                        },
                        trailing = {
                            RubySwitch(
                                checked = enabled,
                                enabled = !isApps,
                                onCheckedChange = if (isApps) {
                                    null
                                } else {
                                    { checked ->
                                        viewModel.onEvent(SettingsEvent.SetSearchProviderEnabled(providerId, checked))
                                    }
                                },
                            )
                        },
                    )
                    if (index < SearchProviderIds.ALL.lastIndex) {
                        SettingsRowDivider()
                    }
                }
            }
        }
    }
}

/**
 * Single-choice picker for the web search engine with a checkmark on the selected row.
 * Seçili satırda onay işareti bulunan tek seçimli web arama motoru ekranı.
 */
@Composable
fun WebSearchEngineScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_web_search),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            SettingsGroupCard {
                WebSearchEngine.entries.forEachIndexed { index, engine ->
                    val isSelected = state.settings.webSearchEngine == engine
                    SettingsRow(
                        icon = null,
                        title = stringResource(webSearchEngineLabelRes(engine)),
                        role = Role.RadioButton,
                        onClick = { viewModel.onEvent(SettingsEvent.SetWebSearchEngine(engine)) },
                        trailing = if (isSelected) {
                            {
                                Icon(
                                    imageVector = RubyIcons.Check,
                                    contentDescription = null,
                                    tint = colors.vurgu,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        } else {
                            null
                        },
                    )
                    if (index < WebSearchEngine.entries.lastIndex) {
                        SettingsRowDivider()
                    }
                }
            }
        }
    }
}
