// ViewModel-connected widget wrappers (second layer of the mandatory two-layer architecture).
// Why separate: each stateless XxxWidget stays pure for screenshot tests, while these wrappers
// connect directly to HomeViewModel when hosted on the live home screen.
//
// ViewModel'e bağlı widget sarmalayıcıları (zorunlu iki katmanlı mimarinin ikinci katmanı).
// Neden ayrı: her durumsuz XxxWidget ekran görüntüsü testleri için saf kalırken, bu sarmalayıcılar
// canlı ana ekranda HomeViewModel'e bağlanır.
package com.shurai.ruby.feature.home.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.feature.home.vm.HomeEvent
import com.shurai.ruby.feature.home.vm.HomeViewModel

@Composable
fun MusicWidgetHost(
    viewModel: HomeViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val widgets by viewModel.widgetsState.collectAsStateWithLifecycle()
    val onAction: (MusicAction) -> Unit = { action -> viewModel.onEvent(HomeEvent.Music(action)) }
    if (compact) {
        MusicCompactWidget(state = widgets.music, onAction = onAction, modifier = modifier)
    } else {
        MusicWidget(state = widgets.music, onAction = onAction, modifier = modifier)
    }
}

@Composable
fun AgendaWidgetHost(
    viewModel: HomeViewModel,
    onRequestCalendarPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val widgets by viewModel.widgetsState.collectAsStateWithLifecycle()
    AgendaWidget(
        state = widgets.agenda,
        onAction = { action ->
            if (action is AgendaAction.RequestPermission) {
                onRequestCalendarPermission()
            } else {
                viewModel.onEvent(HomeEvent.Agenda(action))
            }
        },
        modifier = modifier,
    )
}

@Composable
fun ClockWidgetHost(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier,
) {
    val widgets by viewModel.widgetsState.collectAsStateWithLifecycle()
    ClockWidget(
        state = widgets.clock,
        onAction = { action -> viewModel.onEvent(HomeEvent.Clock(action)) },
        modifier = modifier,
    )
}

@Composable
fun BatteryWidgetHost(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier,
) {
    val widgets by viewModel.widgetsState.collectAsStateWithLifecycle()
    BatteryWidget(
        state = widgets.battery,
        onAction = { action -> viewModel.onEvent(HomeEvent.Battery(action)) },
        modifier = modifier,
    )
}

@Composable
fun QuickWidgetHost(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier,
) {
    val widgets by viewModel.widgetsState.collectAsStateWithLifecycle()
    QuickWidget(
        state = widgets.quick,
        onAction = { action -> viewModel.onEvent(HomeEvent.Quick(action)) },
        modifier = modifier,
    )
}

@Composable
fun ContactsWidgetHost(
    viewModel: HomeViewModel,
    onRequestContactsPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val widgets by viewModel.widgetsState.collectAsStateWithLifecycle()
    ContactsWidget(
        state = widgets.contacts,
        onAction = { action ->
            if (action is ContactsAction.RequestPermission) {
                onRequestContactsPermission()
            } else {
                viewModel.onEvent(HomeEvent.Contacts(action))
            }
        },
        modifier = modifier,
    )
}
