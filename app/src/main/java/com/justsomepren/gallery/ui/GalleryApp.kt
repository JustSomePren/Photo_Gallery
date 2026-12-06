package com.justsomepren.gallery.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.justsomepren.gallery.GalleryViewModel
import com.justsomepren.gallery.Screen
import com.justsomepren.gallery.data.CalendarItem
import com.justsomepren.gallery.data.CalendarLink
import com.justsomepren.gallery.data.Event
import com.justsomepren.gallery.data.GooglePhotos
import com.justsomepren.gallery.data.MediaItem
import com.justsomepren.gallery.data.formatDay
import com.justsomepren.gallery.data.Source
import com.justsomepren.gallery.data.batteryFlow
import com.justsomepren.gallery.data.uploads
import com.justsomepren.gallery.data.filterBy
import com.justsomepren.gallery.data.inPlaces
import com.justsomepren.gallery.data.suggestAlbumName
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role

/** True when the battery is low and the app should do as little work as possible. */
val LocalSaver = compositionLocalOf { false }

val MEDIA_PERMISSIONS = arrayOf(
    Manifest.permission.READ_MEDIA_IMAGES,
    Manifest.permission.READ_MEDIA_VIDEO,
    Manifest.permission.ACCESS_MEDIA_LOCATION,
)

@Composable
fun GalleryApp(vm: GalleryViewModel = viewModel()) {
    val context = LocalContext.current
    val battery by remember { context.batteryFlow() }.collectAsStateWithLifecycle(null)
    val threshold by vm.prefs.threshold.collectAsStateWithLifecycle()
    val saver = battery?.saver(threshold) ?: false

    SideEffect { vm.saver = saver }
    LowerRefreshRate(saver)

    GalleryTheme(saver) {
        CompositionLocalProvider(LocalSaver provides saver) {
            Surface(Modifier.fillMaxSize()) {
                var granted by remember { mutableStateOf(hasMediaAccess(context)) }
                LifecycleResumeEffect(Unit) {
                    granted = hasMediaAccess(context)
                    onPauseOrDispose {}
                }
                if (granted) Main(vm) else PermissionScreen { granted = hasMediaAccess(context) }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Main(vm: GalleryViewModel) {
    LifecycleStartEffect(Unit) {
        vm.setActive(true)
        onStopOrDispose { vm.setActive(false) }
    }
    SystemBarIcons(
        light = MaterialTheme.colorScheme.background.luminance() > 0.5f && vm.stack.lastOrNull() !is Screen.Viewer,
    )
    val context = LocalContext.current
    val media by vm.media.collectAsStateWithLifecycle()
    val albums by vm.prefs.albums.collectAsStateWithLifecycle()
    val trashed by vm.trashed.collectAsStateWithLifecycle()
    val queue by vm.prefs.queue.collectAsStateWithLifecycle()
    val failed by vm.prefs.failed.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }
    var choosingPlaces by rememberSaveable { mutableStateOf(false) }
    val shown by vm.prefs.shownPlaces.collectAsStateWithLifecycle()

    val all = media ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val stack = vm.stack
    val back: () -> Unit = { stack.removeAt(stack.lastIndex) }
    BackHandler(stack.isNotEmpty(), back)

    val events by vm.prefs.events.collectAsStateWithLifecycle()
    val calendarItems by vm.calendarItems.collectAsStateWithLifecycle()
    val calendar by vm.prefs.calendarView.collectAsStateWithLifecycle()
    val openSending = { vm.tab = SENDING_TAB }

    fun itemsOf(source: Source) = when (source) {
        Source.Trash -> trashed
        is Source.Uploads -> all.uploads(source, queue, failed)
        // The choice of places belongs to Fotky and its calendar; albums always show everything
        Source.All -> all.inPlaces(shown)
        is Source.Period -> all.filterBy(source, albums).let { if (source.cameraOnly) it.inPlaces(shown) else it }
        else -> all.filterBy(source, albums)
    }

    @Composable
    fun browser(
        source: Source,
        onBack: (() -> Unit)?,
        // Scroll position and selection belong to this key; an event keeps its own while it is edited.
        stateKey: Source = source,
        header: @Composable () -> Unit = {},
        extraActions: @Composable RowScope.() -> Unit = {},
    ) {
        MediaBrowser(
            source = source,
            stateKey = stateKey.toString(),
            items = remember(all, albums, trashed, queue, failed, source, shown) { itemsOf(source) },
            vm = vm,
            gridState = vm.gridState(stateKey),
            onOpen = { stack.add(Screen.Viewer(source, it.id)) },
            onBack = onBack,
            header = header,
            extraActions = extraActions,
        )
    }

    @Composable
    fun RowScope.photoActions() {
        if (LocalSaver.current) {
            Icon(Icons.Default.BatterySaver, "Úsporný režim", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = { vm.prefs.setCalendarView(!calendar) }) {
            if (calendar) Icon(Icons.Default.GridView, "Mřížka") else Icon(Icons.Default.CalendarMonth, "Kalendář")
        }
        // A tap shows only what is in the phone (or everything again), holding chooses phone and accounts
        val showCloud by vm.prefs.showCloud.collectAsStateWithLifecycle()
        Box(
            Modifier.size(48.dp).clip(CircleShape).combinedClickable(
                role = Role.Button,
                onLongClickLabel = "Vybrat telefon a cloudové účty",
                onLongClick = { choosingPlaces = true },
                onClick = { if (shown.isNotEmpty()) vm.showPlaces(emptySet()) else vm.setShowCloud(!showCloud) },
            ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                shown.isNotEmpty() -> Icon(Icons.Default.FilterAlt, "Ukázat vše", tint = MaterialTheme.colorScheme.primary)
                showCloud -> Icon(Icons.Default.Cloud, "Skrýt fotky, které jsou jen v Google Fotkách")
                else -> Icon(Icons.Default.CloudOff, "Ukázat i fotky, které jsou jen v Google Fotkách")
            }
        }
        IconButton(onClick = { searching = true }) { Icon(Icons.Default.Search, "Hledat v Google Fotkách") }
    }

    when (val top = stack.lastOrNull()) {
        is Screen.Viewer -> Viewer(
            // The photos it opened with, so unfavoriting in Favorites does not jump to another photo.
            items = vm.viewerPhotos(top) { itemsOf(top.source).map { it.id } }.let { shown ->
                remember(shown, all) {
                    val byId = all.associateBy { it.id }
                    shown.mapNotNull(byId::get)
                }
            },
            startId = top.startId,
            vm = vm,
            onBack = back,
        )
        // A day from the calendar, or the time of an event from the Kalendář app
        is Screen.Grid -> {
            val linked = calendarItems.firstOrNull { it.source == top.source }
            val day = (top.source as? Source.Period)?.takeIf { it.start == it.end }?.start
            browser(
                top.source,
                back,
                header = { if (day != null) DayEvents(day, calendarItems, all) { stack.add(Screen.Grid(it)) } },
            ) {
                if (linked != null) {
                    IconButton(onClick = { CalendarLink.openEvent(context, linked.id, linked.begin) }) {
                        Icon(Icons.Default.Event, "Otevřít v Kalendáři")
                    }
                }
            }
        }
        is Screen.PickForAlbum -> {
            val album = albums.firstOrNull { it.id == top.albumId }
            var naming by remember { mutableStateOf<List<MediaItem>?>(null) }
            MediaBrowser(
                source = Source.All,
                stateKey = "pick:${top.albumId}",
                items = all,
                vm = vm,
                gridState = vm.gridState(Source.Album("pick", "")),
                onOpen = {},
                onBack = back,
                pickConfirm = if (album != null) "Přidat" else "Další",
                onPicked = { picked ->
                    if (album != null) {
                        vm.prefs.addToAlbum(album.id, picked)
                        back()
                    } else {
                        naming = picked
                    }
                },
            )
            naming?.let { picked ->
                TextInputDialog(
                    title = "Nové album",
                    confirm = "Vytvořit",
                    initial = remember(picked) { suggestAlbumName(picked, events) },
                    onDismiss = { naming = null },
                ) { name ->
                    val id = vm.prefs.createAlbum(name, picked)
                    naming = null
                    back()
                    stack.add(Screen.Grid(Source.Album(id, name)))
                }
            }
        }
        is Screen.PickToSend -> {
            // After the photos went into the queue the screen closes by itself
            DisposableEffect(top) {
                vm.dialogs.afterSend = back
                onDispose { vm.dialogs.afterSend = null }
            }
            MediaBrowser(
                source = Source.All,
                stateKey = top.toString(),
                items = remember(all, top) { vm.recentCamera(top.days) },
                vm = vm,
                gridState = vm.gridState(Source.Album("send", "")),
                onOpen = {},
                onBack = back,
                pickConfirm = "Poslat",
                onPicked = { picked ->
                    // Kept ticked in case the dialog is cancelled
                    vm.selection(top.toString()).value = picked.map { it.id }.toSet()
                    if (picked.isNotEmpty()) vm.dialogs.sending = picked
                },
            )
        }
        is Screen.EventPhotos -> {
            val event = events.firstOrNull { it.id == top.eventId }
            if (event == null) {
                // Deleted in the editor.
                LaunchedEffect(Unit) { back() }
            } else {
                browser(event.source, back, stateKey = vm.eventStateKey(event)) {
                    IconButton(onClick = { vm.editingEvent = event }) { Icon(Icons.Default.Edit, "Upravit událost") }
                }
            }
        }
        null -> Scaffold(
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                NavigationBar {
                    TABS.forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = vm.tab == index,
                            onClick = { vm.tab = index },
                            icon = { Icon(icon, null) },
                            label = { Text(label) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).consumeWindowInsets(WindowInsets.navigationBars)) {
                when (vm.tab) {
                    0 -> if (calendar) {
                        CalendarScreen(all.inPlaces(shown), events, calendarItems, vm, openSending, actions = { photoActions() }) { stack.add(it) }
                    } else {
                        browser(Source.All, onBack = null, header = { StatusStrip(vm, openSending) }) { photoActions() }
                    }
                    1 -> browser(Source.Favorites, onBack = null)
                    2 -> AlbumsScreen(all, albums, events, vm, onNewAlbum = { stack.add(Screen.PickForAlbum(null)) }) { stack.add(Screen.Grid(it)) }
                    SENDING_TAB -> SendingScreen(vm)
                    else -> SettingsScreen(vm)
                }
            }
        }
    }

    vm.editingEvent?.let { EventEditor(it, vm) { vm.editingEvent = null } }

    if (choosingPlaces) PlacesDialog(vm, all) { choosingPlaces = false }

    if (searching) {
        TextInputDialog(
            title = "Hledat v Google Fotkách",
            confirm = "Hledat",
            onDismiss = { searching = false },
            onConfirm = {
                searching = false
                GooglePhotos.search(context, it)
            },
        )
    }
}

private const val SENDING_TAB = 3

private val TABS = listOf(
    "Fotky" to Icons.Default.Photo,
    "Oblíbené" to Icons.Default.Favorite,
    "Alba" to Icons.Default.PhotoAlbum,
    "Odesílání" to Icons.Default.CloudUpload,
    "Nastavení" to Icons.Default.Settings,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarScreen(
    media: List<MediaItem>,
    events: List<Event>,
    calendarItems: List<CalendarItem>,
    vm: GalleryViewModel,
    openSending: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    onOpen: (Screen) -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Fotky") }, actions = actions) }) { padding ->
        val zoom by vm.prefs.calendarZoom.collectAsStateWithLifecycle()
        val columns by vm.prefs.gridColumns.collectAsStateWithLifecycle()
        CalendarView(
            media = media,
            events = events,
            calendarItems = calendarItems,
            zoom = zoom,
            columns = columns,
            currentColumns = { vm.prefs.gridColumns.value },
            state = vm.calendarState,
            contentPadding = padding,
            header = { StatusStrip(vm, openSending) },
            onZoom = vm.prefs::setCalendarZoom,
            onColumns = vm.prefs::setGridColumns,
            onDay = { onOpen(Screen.Grid(Source.Period(formatDay(it), it, it, cameraOnly = true))) },
            onPhoto = { day, item -> onOpen(Screen.Viewer(Source.Period(formatDay(day), day, day, cameraOnly = true), item.id)) },
            onNewEvent = vm::newEvent,
            onEvent = { onOpen(Screen.EventPhotos(it.id)) },
        )
    }
}

@Composable
private fun PermissionScreen(onResult: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onResult()
        // After two refusals Android stops asking; only the app settings can allow it then.
        val activity = context as? Activity
        if (!hasMediaAccess(context) && activity?.shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_IMAGES) == false) {
            GooglePhotos.appSettings(context, context.packageName)
        }
    }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Galerie potřebuje přístup k fotkám a videím.", style = MaterialTheme.typography.titleMedium)
        Text("Fotky zůstávají v telefonu. Ven jde jen to, co sám pošleš do cloudu.")
        Button(onClick = { launcher.launch(MEDIA_PERMISSIONS) }) { Text("Povolit přístup") }
    }
}

fun hasFullAccess(context: Context) =
    context.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED

private fun hasMediaAccess(context: Context) = listOf(
    Manifest.permission.READ_MEDIA_IMAGES,
    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
).any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

@Composable
private fun GalleryTheme(saver: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = saver || isSystemInDarkTheme()
    var scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    if (saver) {
        // Pure black pixels are switched off on the OLED screen.
        scheme = scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color.Black,
            surfaceVariant = Color(0xFF111111),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/** Dark icons on a light background and white icons on black (saver mode, viewer). */
@Composable
private fun SystemBarIcons(light: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}

/** The Pixel screen runs at up to 120 Hz; 60 Hz is plenty for browsing on low battery. */
@Composable
private fun LowerRefreshRate(saver: Boolean) {
    val activity = LocalContext.current as? Activity ?: return
    LaunchedEffect(saver) {
        val window = activity.window
        window.attributes = window.attributes.apply { preferredRefreshRate = if (saver) 60f else 0f }
    }
}
