package com.yannickpulver.gridline.ui.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import compose.icons.TablerIcons
import compose.icons.tablericons.CircleCheck
import compose.icons.tablericons.Dots
import compose.icons.tablericons.Logout
import compose.icons.tablericons.Pin
import compose.icons.tablericons.SquarePlus
import compose.icons.tablericons.Plus
import compose.icons.tablericons.Trash
import compose.icons.tablericons.Upload
import compose.icons.tablericons.X
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import com.yannickpulver.gridline.data.dto.InstaAccountDto
import com.yannickpulver.gridline.ui.feed.model.DisplayItem

@Composable
fun FeedScreen(component: FeedComponent, modifier: Modifier = Modifier) {
    val state = component.state.collectAsState()

    val selectedItem = remember { mutableStateOf<DisplayItem.SupabaseItem?>(null) }

    component.pinnedLinks.collectAsState().value?.let { links ->
        PinnedPostsDialog(
            links = links,
            onSave = component::savePinnedPosts,
            onDismiss = component::dismissPinnedPosts
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { TopBar(state.value, component) }
    ) {
        BoxWithConstraints(
            modifier = modifier.fillMaxSize().padding(top = it.calculateTopPadding())
        ) {
            val isWide = maxWidth >= 600.dp

            val feedArea: @Composable () -> Unit = {
                Feed(
                    state = state.value,
                    onMove = component::onMove,
                    onDelete = component::onDelete,
                    onItemClick = {
                        selectedItem.value =
                            if (selectedItem.value?.key == it.key) null else it
                    },
                    showBorders = state.value.showBorders,
                    onHide = component::hideImage
                )
            }

            if (isWide) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { feedArea() }
                    Box(Modifier.width(320.dp).fillMaxHeight()) {
                        BottomContainer(
                            selectedItem = selectedItem,
                            component = component,
                            state = state.value,
                            sidePanel = true
                        )
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) { feedArea() }
                    BottomContainer(
                        selectedItem = selectedItem,
                        component = component,
                        state = state.value,
                        sidePanel = false
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    state: FeedViewState,
    component: FeedComponent
) {
    Column {
        Box(
            modifier = Modifier.fillMaxWidth().statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            PhotoPickerWrapper(component::addImages) { onClick ->
                IconButton(
                    onClick = onClick,
                    modifier = Modifier.align(Alignment.CenterStart).size(32.dp)
                ) {
                    Icon(
                        imageVector = TablerIcons.Plus,
                        contentDescription = "Add images",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            state.account?.let { AccountTitle(it) } ?: Text(
                "Gridline",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Menu(
                addPlaceholder = component::addPlaceholder,
                editPinnedPosts = component::editPinnedPosts,
                reset = component::reset,
                toggleBorders = { component.toggleBorders() },
                icon = {
                    Icon(
                        imageVector = TablerIcons.Dots,
                        contentDescription = "Menu",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                containerColor = Color.Transparent,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
        Divider()
    }
}

/** The logged-in Instagram account, like the name on top of an Instagram profile. */
@Composable
private fun AccountTitle(account: InstaAccountDto, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        account.profilePictureUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = "Profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(20.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        Text(
            account.username,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun BottomContainer(
    selectedItem: MutableState<DisplayItem.SupabaseItem?>,
    component: FeedComponent,
    state: FeedViewState,
    sidePanel: Boolean
) {
    if (sidePanel) {
        BottomContainerContent(selectedItem, component, state, sidePanel = true)
    } else {
        AnimatedVisibility(
            visible = selectedItem.value != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            BottomContainerContent(selectedItem, component, state, sidePanel = false)
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun BottomContainerContent(
    selectedItem: MutableState<DisplayItem.SupabaseItem?>,
    component: FeedComponent,
    state: FeedViewState,
    sidePanel: Boolean
) {
    LaunchedEffect(Unit) {
        component.fetchPossibleImages()
    }

    val lazyListState = rememberLazyGridState()

    var selectionMode by remember { mutableStateOf(false) }
    val selectedPaths = remember { mutableStateOf(setOf<String>()) }

    // Reset selection when panel is closed
    LaunchedEffect(selectedItem.value) {
        if (selectedItem.value == null) {
            selectionMode = false
            selectedPaths.value = emptySet()
        }
    }

    LaunchedEffect(state.storedImages, selectedItem.value?.url) {
        val index =
            state.storedImages.map { it.url }.indexOf(selectedItem.value?.url)
        if (index != -1) {
            lazyListState.animateScrollToItem((index - 1).coerceAtLeast(0))
        }
    }

    val bg = if (sidePanel) Color.Black else Color.White
    val fg = if (sidePanel) Color.White else Color.Black
    Column(
        Modifier
            .background(bg)
            .then(if (sidePanel) Modifier.fillMaxSize() else Modifier)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = if (sidePanel) Modifier.fillMaxWidth() else Modifier.align(Alignment.End),
            horizontalArrangement = if (sidePanel) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sidePanel) {
                Text(
                    text = if (selectedItem.value == null) "No image selected" else "",
                    color = fg,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) {
                IconButton(
                    onClick = {
                        selectedPaths.value.forEach { path -> component.removeImage(path) }
                        selectedPaths.value = emptySet()
                        selectionMode = false
                    }
                ) {
                    Icon(
                        imageVector = TablerIcons.Trash,
                        contentDescription = "Delete selected",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = {
                    selectionMode = false
                    selectedPaths.value = emptySet()
                }) {
                    Icon(
                        imageVector = TablerIcons.X,
                        contentDescription = "Cancel selection",
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                PhotoPickerWrapper(addImages = component::storeImages) { onClick ->
                    IconButton(onClick = onClick) {
                        Icon(
                            imageVector = TablerIcons.Upload,
                            contentDescription = "Upload",
                            tint = fg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (!sidePanel) {
                    IconButton(onClick = { selectedItem.value = null }) {
                        Icon(
                            imageVector = TablerIcons.X,
                            contentDescription = "Close",
                            tint = fg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            }
        }

        val itemClick: (String, String, Boolean) -> Unit = { path, url, isSelected ->
            if (selectionMode) {
                selectedPaths.value = if (isSelected) {
                    selectedPaths.value - path
                } else {
                    selectedPaths.value + path
                }
                if (selectedPaths.value.isEmpty()) selectionMode = false
            } else {
                selectedItem.value?.let { current ->
                    component.exchangeImage(current, url)
                    selectedItem.value = current.copy(url = url, file = null)
                }
            }
        }

        if (sidePanel) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(8.dp)
            ) {
                itemsIndexed(state.storedImages) { _, (path, url) ->
                    val isSelected = selectedPaths.value.contains(path)
                    val isActive = !selectionMode && selectedItem.value?.url == url
                    StoredImageCell(
                        url = url,
                        isSelected = isSelected,
                        isActive = isActive,
                        onClick = { itemClick(path, url, isSelected) },
                        onLongClick = {
                            selectionMode = true
                            selectedPaths.value = selectedPaths.value + path
                        },
                        modifier = Modifier.fillMaxWidth().height(96.dp)
                    )
                }
            }
        } else {
            val rows = if (state.storedImages.size > 10) 2 else 1
            LazyHorizontalGrid(
                rows = GridCells.Fixed(rows),
                state = lazyListState,
                modifier = Modifier.fillMaxWidth().height(72.dp * rows + 8.dp * 2 + 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(8.dp)
            ) {
                itemsIndexed(state.storedImages) { _, (path, url) ->
                    val isSelected = selectedPaths.value.contains(path)
                    val isActive = !selectionMode && selectedItem.value?.url == url
                    StoredImageCell(
                        url = url,
                        isSelected = isSelected,
                        isActive = isActive,
                        onClick = { itemClick(path, url, isSelected) },
                        onLongClick = {
                            selectionMode = true
                            selectedPaths.value = selectedPaths.value + path
                        },
                        modifier = Modifier.size(72.dp)
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun StoredImageCell(
    url: String,
    isSelected: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(
                when {
                    isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.error)
                    isActive -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                    else -> Modifier
                }
            )
    ) {
        SubcomposeAsyncImage(
            model = url,
            loading = { ImageLoader() },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
            )
        }
    }
}

@Composable
fun ImageLoader() {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
    }
}

@Composable
fun Menu(
    addPlaceholder: () -> Unit,
    editPinnedPosts: () -> Unit,
    reset: () -> Unit,
    toggleBorders: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Black,
) {
    var expanded by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 1.dp) {
        Box(
            modifier = modifier.wrapContentSize(Alignment.TopEnd)
        ) {
            IconButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerColor)
            ) {
                icon()
            }

        // Compact like a macOS menu: small text, icons, rounded highlight
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 12.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(min = 180.dp)
        ) {
            MenuItem("Add Placeholder", TablerIcons.SquarePlus) {
                addPlaceholder()
                expanded = false
            }
            MenuItem("Pinned Posts", TablerIcons.Pin) {
                editPinnedPosts()
                expanded = false
            }
            Box(
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth().height(0.5.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            MenuItem("Logout", TablerIcons.Logout, color = MaterialTheme.colorScheme.error) {
                reset()
                expanded = false
            }
        }
        }
    }
}

@Composable
private fun MenuItem(
    text: String,
    icon: ImageVector,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val highlighted = interaction.collectIsHoveredAsState().value || interaction.collectIsPressedAsState().value
    Row(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent)
            .hoverable(interaction)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Text(text, color = color, fontSize = 13.sp, lineHeight = 16.sp)
    }
}
