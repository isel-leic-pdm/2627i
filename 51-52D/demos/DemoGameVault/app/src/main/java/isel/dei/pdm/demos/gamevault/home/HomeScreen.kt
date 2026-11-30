package isel.dei.pdm.demos.gamevault.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import isel.dei.pdm.demos.gamevault.R
import isel.dei.pdm.demos.gamevault.adapters.fakes.FakeGameCollectionRepository
import isel.dei.pdm.demos.gamevault.collection.games.parts.filters.CollectionFilter
import isel.dei.pdm.demos.gamevault.domain.collection.games.CollectionItem
import isel.dei.pdm.demos.gamevault.ui.theme.DemoGameVaultTheme

/**
 * The composable function that defines the home screen: the app bar, with access to the settings
 * and to secondary features, and the home view contents.
 *
 * @param viewModel The view model for the screen.
 * @param onOpenSettings The callback to be invoked when the user requests the settings.
 * @param onOpenPlatforms The callback to be invoked when the user requests the platforms collection.
 * @param onAddGame The callback to be invoked when the user wants to add a game to the collection.
 * @param onGameSelected The callback to be invoked when the user selects a game being played.
 * @param onFilterSelected The callback to be invoked when the user selects a filter, to browse the
 * collection filtered by it.
 * @param onBrowseAll The callback to be invoked when the user wants to browse the whole collection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit,
    onOpenPlatforms: () -> Unit,
    onAddGame: () -> Unit,
    onGameSelected: (CollectionItem) -> Unit,
    onFilterSelected: (CollectionFilter) -> Unit,
    onBrowseAll: () -> Unit
) {
    val nowPlaying = viewModel.nowPlaying.collectAsStateWithLifecycle().value
    val summary = viewModel.summary.collectAsStateWithLifecycle().value

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.home_settings_description)
                        )
                    }
                    OverflowMenu(onOpenPlatforms = onOpenPlatforms)
                }
            )
        }
    ) { innerPadding ->
        HomeScreenView(
            nowPlaying = nowPlaying,
            summary = summary,
            onRetryNowPlaying = viewModel::onRetryNowPlaying,
            onRetrySummary = viewModel::onRetrySummary,
            onGameSelected = onGameSelected,
            onFilterSelected = onFilterSelected,
            onBrowseAll = onBrowseAll,
            onAddGame = onAddGame,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

/**
 * The app bar's overflow menu, with access to secondary features.
 */
@Composable
private fun OverflowMenu(onOpenPlatforms: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.home_more_options_description)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.home_platforms_menu_label)) },
                onClick = {
                    expanded = false
                    onOpenPlatforms()
                }
            )
        }
    }
}

// Preview utilities

@Suppress("Unused")
class HomeScreenPreviews {

    @Preview(showBackground = true, showSystemUi = true, name = "Home screen")
    @Composable
    fun HomeScreenPreview() {
        DemoGameVaultTheme {
            HomeScreen(
                viewModel = HomeViewModel(FakeGameCollectionRepository(HomeScreenSampleData.entries)),
                onOpenSettings = {},
                onOpenPlatforms = {},
                onAddGame = {},
                onGameSelected = {},
                onFilterSelected = {},
                onBrowseAll = {}
            )
        }
    }
}
