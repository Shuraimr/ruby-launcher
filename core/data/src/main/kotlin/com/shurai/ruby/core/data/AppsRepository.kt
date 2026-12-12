// App list for the UI: sorted with Turkish collation, with a variant that drops hidden apps.
// Arayüz için uygulama listesi: Türkçe sıralamayla dizili; gizli uygulamaları atan bir türü de var.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.platform.AppsSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.Collator
import java.util.Locale

class AppsRepository(
    appsSource: AppsSource,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope,
) {
    // Lazy: loading collation data touches disk, so it happens on the first sort (Default dispatcher).
    // Tembel: sıralama verisi diskten yüklenir; bu yüzden ilk sıralamada (Default dağıtıcı) olur.
    private val collator: Collator by lazy { Collator.getInstance(Locale.forLanguageTag("tr")) }

    /** Every launchable app, including hidden ones (home tiles still need their labels). */
    val allApps: StateFlow<List<AppEntry>> = appsSource.snapshots
        .map { snapshot -> snapshot.apps.sortedWith(compareBy<AppEntry, String>(collator) { it.label }) }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Apps shown in the drawer and search. / Çekmecede ve aramada görünen uygulamalar. */
    val visibleApps: Flow<List<AppEntry>> = combine(
        allApps,
        settingsRepository.settings.map { it.hiddenApps }.distinctUntilChanged(),
    ) { apps, hidden ->
        if (hidden.isEmpty()) apps else apps.filterNot { it.key.id in hidden }
    }.flowOn(Dispatchers.Default)
}
