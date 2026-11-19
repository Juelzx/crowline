package io.github.juelzx.crowline.feature.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.model.PlaceSuggestion

/**
 * Replaces the planner's top bar while searching: a text field that opens with the keyboard and,
 * below it, suggestions as the user types.
 */
@Composable
internal fun PlaceSearchBar(
    state: PlaceSearchState,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onSelect: (PlaceSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        SearchField(query = state.query, onQueryChange = onQueryChange, onClose = onClose)
        when {
            state.results.isNotEmpty() -> SuggestionList(
                places = state.results,
                isLoading = state.isLoading,
                onSelect = onSelect,
            )
            state.isLoading -> SearchCard { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            state.failed -> SearchMessage(stringResource(R.string.feature_planner_search_failed))
            state.isSearchable -> SearchMessage(stringResource(R.string.feature_planner_search_empty))
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    SearchCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(CrowlineIcons.Back),
                    contentDescription = stringResource(R.string.feature_planner_search_close),
                )
            }
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.feature_planner_search_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // Suggestions update while typing; "search" on the keyboard only makes room for them.
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(CrowlineIcons.Close),
                        contentDescription = stringResource(R.string.feature_planner_search_clear),
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionList(places: List<PlaceSuggestion>, isLoading: Boolean, onSelect: (PlaceSuggestion) -> Unit) {
    SearchCard {
        Column {
            // Older suggestions stay visible while newer ones load, so the list doesn't flicker.
            if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(modifier = Modifier.heightIn(max = SuggestionListMaxHeight)) {
                itemsIndexed(places) { index, place ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                    SuggestionRow(place = place, onClick = { onSelect(place) })
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(place: PlaceSuggestion, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(
            painter = painterResource(CrowlineIcons.Place),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column {
            Text(
                text = place.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            place.detailLine()?.let { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchMessage(text: String) {
    SearchCard {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun SearchCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

/**
 * What tells equally named places apart: "45879 Gelsenkirchen, Nordrhein-Westfalen, Deutschland".
 * Parts that only repeat the name (the city of Bremen lies in the state of Bremen) are left out.
 */
internal fun PlaceSuggestion.detailLine(): String? {
    val locality = locality?.takeIf { it != name }
    val postal = listOfNotNull(postcode, locality).joinToString(" ").ifBlank { null }
    val region = region?.takeIf { it != name && it != locality }
    return listOfNotNull(postal, region, country).joinToString(", ").ifBlank { null }
}

private val SuggestionListMaxHeight = 360.dp
