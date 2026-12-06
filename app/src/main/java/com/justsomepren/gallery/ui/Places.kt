package com.justsomepren.gallery.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.justsomepren.gallery.GalleryViewModel
import com.justsomepren.gallery.data.CLOUD_PREFIX
import com.justsomepren.gallery.data.MediaItem
import com.justsomepren.gallery.data.PHONE

fun placeLabel(place: String): String = when {
    place == PHONE -> "V telefonu"
    place == CLOUD_PREFIX -> "Cloud – neznámý účet"
    else -> place.removePrefix(CLOUD_PREFIX)
}

/** The phone first, then every cloud account the app knows, each once. */
fun knownPlaces(vm: GalleryViewModel, media: List<MediaItem>): List<String> =
    (listOf(PHONE) + vm.prefs.accountsDefaultFirst.map { CLOUD_PREFIX + it } + media.filter { it.cloud }.map { it.place }.sorted()).distinct()

/** Ticks for the phone and each cloud account; only the ticked ones show in Fotky. */
@Composable
fun PlacesDialog(vm: GalleryViewModel, media: List<MediaItem>, onDismiss: () -> Unit) {
    val current by vm.prefs.shownPlaces.collectAsStateWithLifecycle()
    val places = remember(media) { knownPlaces(vm, media) }
    val counts = remember(media) { media.groupingBy { it.place }.eachCount() }
    val showCloud by vm.prefs.showCloud.collectAsStateWithLifecycle()
    var chosen by rememberSaveable { mutableStateOf(current.ifEmpty { if (showCloud) places.toSet() else setOf(PHONE) }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Co ukazovat") },
        text = {
            Column {
                places.forEach { place ->
                    Row(
                        Modifier.fillMaxWidth().clickable { chosen = if (place in chosen) chosen - place else chosen + place },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(place in chosen, onCheckedChange = null)
                        Column(Modifier.weight(1f)) {
                            Text(placeLabel(place))
                            val count = counts[place]
                            Text(
                                when {
                                    place == PHONE -> "${count ?: 0} fotek a videí"
                                    count != null -> "$count jen v cloudu"
                                    else -> "jen v cloudu"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Hint("Fotky z telefonu, které už jsou i v cloudu, mají v rohu mráček s fajfkou.")
            }
        },
        confirmButton = {
            TextButton(enabled = chosen.isNotEmpty(), onClick = {
                vm.showPlaces(if (chosen.containsAll(places)) emptySet() else chosen)
                onDismiss()
            }) { Text("Zobrazit") }
        },
        dismissButton = {
            TextButton(onClick = {
                vm.showPlaces(emptySet())
                onDismiss()
            }) { Text("Vše") }
        },
    )
}

/** Shown above the photos while only some places are shown; a tap shows everything again. */
@Composable
fun PlacesChip(vm: GalleryViewModel) {
    val shown by vm.prefs.shownPlaces.collectAsStateWithLifecycle()
    if (shown.isEmpty()) return
    AssistChip(
        onClick = { vm.showPlaces(emptySet()) },
        label = { Text("Jen: " + shown.sorted().joinToString { placeLabel(it) }) },
        leadingIcon = { Icon(Icons.Default.FilterAlt, null, Modifier.size(18.dp)) },
        trailingIcon = { Icon(Icons.Default.Close, "Ukázat vše", Modifier.size(18.dp)) },
    )
}
