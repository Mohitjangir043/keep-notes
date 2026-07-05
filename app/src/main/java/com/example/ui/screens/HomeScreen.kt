package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Note
import com.example.ui.LayoutStyle
import com.example.ui.NoteCategory
import com.example.ui.NoteViewModel
import com.example.ui.SortOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: NoteViewModel,
    onNavigateToEditor: (Int) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val notes by viewModel.notesList.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val layoutStyle by viewModel.layoutStyle.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val isSystemDark = viewModel.isDarkMode.collectAsState().value

    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (selectedCategory != NoteCategory.TRASH) {
                FloatingActionButton(
                    onClick = {
                        viewModel.createEmptyNote { newNoteId ->
                            onNavigateToEditor(newNoteId)
                        }
                    },
                    modifier = Modifier.testTag("add_note_fab"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add New Note")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Elegant top search bar + logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Bar Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_search_input"),
                    placeholder = { Text("Search your notes...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                )

                // Layout Style Toggle Icon
                IconButton(
                    onClick = {
                        val nextStyle = if (layoutStyle == LayoutStyle.GRID) LayoutStyle.LIST else LayoutStyle.GRID
                        viewModel.setLayoutStyle(nextStyle)
                    },
                    modifier = Modifier.testTag("layout_style_toggle")
                ) {
                    Icon(
                        imageVector = if (layoutStyle == LayoutStyle.GRID) Icons.Default.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle Grid/List layout",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Sort Action Menu Box
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("sort_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = "Sort Options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Last Modified First") },
                            leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                            onClick = {
                                viewModel.setSortOption(SortOption.DATE_EDITED)
                                showSortMenu = false
                            },
                            trailingIcon = {
                                if (sortOption == SortOption.DATE_EDITED) Icon(
                                    Icons.Default.Check,
                                    contentDescription = null
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Date Created First") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                            onClick = {
                                viewModel.setSortOption(SortOption.DATE_CREATED)
                                showSortMenu = false
                            },
                            trailingIcon = {
                                if (sortOption == SortOption.DATE_CREATED) Icon(
                                    Icons.Default.Check,
                                    contentDescription = null
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Alphabetical (A-Z)") },
                            leadingIcon = { Icon(Icons.Default.SortByAlpha, contentDescription = null) },
                            onClick = {
                                viewModel.setSortOption(SortOption.ALPHABETICAL)
                                showSortMenu = false
                            },
                            trailingIcon = {
                                if (sortOption == SortOption.ALPHABETICAL) Icon(
                                    Icons.Default.Check,
                                    contentDescription = null
                                )
                            }
                        )
                    }
                }

                // Settings Navigation Button
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.testTag("settings_navigation_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Categories horizontal selection carousel
            val categories = listOf(
                Triple("All", NoteCategory.ALL, Icons.Default.Notes),
                Triple("Pinned", NoteCategory.PINNED, Icons.Default.PushPin),
                Triple("Favorites", NoteCategory.FAVORITES, Icons.Default.Favorite),
                Triple("Archived", NoteCategory.ARCHIVED, Icons.Default.Archive),
                Triple("Trash", NoteCategory.TRASH, Icons.Default.Delete)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { (label, category, icon) ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setSelectedCategory(category) },
                        label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = { Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("category_chip_$label")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Trash Banner to empty trash quickly
            if (selectedCategory == NoteCategory.TRASH && notes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notes are deleted permanently.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    TextButton(
                        onClick = {
                            viewModel.emptyTrash()
                            Toast.makeText(context, "Trash cleared!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Empty Trash", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Notes representation (Grid vs List) with beautiful empty states
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) {
                if (notes.isEmpty()) {
                    EmptyNotesState(selectedCategory)
                } else {
                    if (layoutStyle == LayoutStyle.GRID) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 80.dp, top = 8.dp)
                        ) {
                            items(notes, key = { it.id }) { note ->
                                NoteCard(
                                    note = note,
                                    isDarkMode = isSystemDark,
                                    onClick = { onNavigateToEditor(note.id) },
                                    onLongClick = {
                                        // Quick Toggle Pin
                                        if (!note.isTrashed) {
                                            viewModel.togglePin(note)
                                            val msg = if (note.isPinned) "Unpinned note" else "Pinned note"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        // List Layout
                        androidx.compose.foundation.lazy.LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 80.dp, top = 8.dp)
                        ) {
                            items(notes, key = { it.id }) { note ->
                                NoteCard(
                                    note = note,
                                    isDarkMode = isSystemDark,
                                    onClick = { onNavigateToEditor(note.id) },
                                    onLongClick = {
                                        if (!note.isTrashed) {
                                            viewModel.togglePin(note)
                                            val msg = if (note.isPinned) "Unpinned note" else "Pinned note"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    // Elegant background blending
    val cardBackground = remember(note.colorHex, isDarkMode) {
        if (note.colorHex != null) {
            val baseColor = Color(android.graphics.Color.parseColor(note.colorHex))
            if (isDarkMode) {
                // Highly refined subtle tone blending for AMOLED/Dark display
                Color(
                    red = baseColor.red * 0.15f + 0.12f,
                    green = baseColor.green * 0.15f + 0.12f,
                    blue = baseColor.blue * 0.15f + 0.15f,
                    alpha = 1.0f
                )
            } else {
                baseColor.copy(alpha = 0.8f)
            }
        } else {
            // Default elegant Card values
            if (isDarkMode) Color(0xFF1E293B) else Color(0xFFF1F5F9)
        }
    }

    val onCardColor = if (note.colorHex != null && !isDarkMode) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val formattedDate = remember(note.lastModifiedAt) {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        sdf.format(Date(note.lastModifiedAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("note_card_${note.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        border = if (note.isPinned) androidx.compose.foundation.BorderStroke(
            1.5.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        ) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Title & Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = note.title.ifEmpty { "Untitled" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = onCardColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned Note",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (note.isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Favorited Note",
                            tint = Color.Red.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Content Snippet
            if (note.content.isNotEmpty()) {
                Text(
                    text = note.content,
                    fontSize = 13.sp,
                    color = onCardColor.copy(alpha = 0.7f),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Footer: Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedDate,
                    fontSize = 10.sp,
                    color = onCardColor.copy(alpha = 0.5f)
                )

                if (note.isArchived) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = "Archived Note",
                        tint = onCardColor.copy(alpha = 0.4f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyNotesState(category: NoteCategory) {
    val title = when (category) {
        NoteCategory.ALL -> "No notes here yet"
        NoteCategory.PINNED -> "No pinned notes"
        NoteCategory.FAVORITES -> "No favorites yet"
        NoteCategory.ARCHIVED -> "No archived notes"
        NoteCategory.TRASH -> "Trash is empty"
    }

    val subtitle = when (category) {
        NoteCategory.ALL -> "Tap the Add Button below to capture your first brilliant thought."
        NoteCategory.PINNED -> "Long press a note card to pin important notes to the top."
        NoteCategory.FAVORITES -> "Open any note and tap the heart icon to add notes here."
        NoteCategory.ARCHIVED -> "Keep your workspace clean by archiving notes instead of deleting them."
        NoteCategory.TRASH -> "Trash is clean! Deleted notes will stay here before removal."
    }

    val icon: ImageVector = when (category) {
        NoteCategory.ALL -> Icons.Default.EditNote
        NoteCategory.PINNED -> Icons.Default.PushPin
        NoteCategory.FAVORITES -> Icons.Default.FavoriteBorder
        NoteCategory.ARCHIVED -> Icons.Default.Archive
        NoteCategory.TRASH -> Icons.Default.DeleteOutline
    }

    val iconBgColor = when (category) {
        NoteCategory.ALL -> MaterialTheme.colorScheme.primaryContainer
        NoteCategory.PINNED -> MaterialTheme.colorScheme.secondaryContainer
        NoteCategory.FAVORITES -> Color(0xFFFFEBEE)
        NoteCategory.ARCHIVED -> MaterialTheme.colorScheme.tertiaryContainer
        NoteCategory.TRASH -> MaterialTheme.colorScheme.errorContainer
    }

    val iconColor = when (category) {
        NoteCategory.ALL -> MaterialTheme.colorScheme.onPrimaryContainer
        NoteCategory.PINNED -> MaterialTheme.colorScheme.onSecondaryContainer
        NoteCategory.FAVORITES -> Color.Red
        NoteCategory.ARCHIVED -> MaterialTheme.colorScheme.onTertiaryContainer
        NoteCategory.TRASH -> MaterialTheme.colorScheme.onErrorContainer
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // High-fidelity stylized icon wrapper
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(iconBgColor, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier.widthIn(max = 280.dp)
        )
    }
}
