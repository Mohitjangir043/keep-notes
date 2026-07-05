package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.LayoutStyle
import com.example.ui.NoteViewModel
import com.example.ui.SortOption
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: NoteViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val layoutStyle by viewModel.layoutStyle.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    // SAF File Creator Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
        onResult = { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    try {
                        val activeNotes = viewModel.activeNotesFlow.first()
                        val archivedNotes = viewModel.archivedNotesFlow.first()
                        val trashedNotes = viewModel.trashedNotesFlow.first()

                        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        val stringBuilder = StringBuilder()

                        stringBuilder.append("=========================================\n")
                        stringBuilder.append("         KEEP NOTES BACKUP EXPORT        \n")
                        stringBuilder.append("Exported: ${dateFormat.format(Date())}\n")
                        stringBuilder.append("Total Notes: ${activeNotes.size + archivedNotes.size + trashedNotes.size}\n")
                        stringBuilder.append("=========================================\n\n")

                        fun appendNotesSection(title: String, list: List<com.example.data.Note>) {
                            stringBuilder.append("=== $title (${list.size}) ===\n\n")
                            list.forEachIndexed { index, note ->
                                stringBuilder.append("--- NOTE ${index + 1} ---\n")
                                stringBuilder.append("Title: ${note.title.ifEmpty { "Untitled" }}\n")
                                stringBuilder.append("Created: ${dateFormat.format(Date(note.createdAt))}\n")
                                stringBuilder.append("Modified: ${dateFormat.format(Date(note.lastModifiedAt))}\n")
                                val statusList = mutableListOf<String>()
                                if (note.isPinned) statusList.add("Pinned")
                                if (note.isFavorite) statusList.add("Favorite")
                                if (note.isArchived) statusList.add("Archived")
                                if (note.isTrashed) statusList.add("Trashed")
                                stringBuilder.append("Status: ${statusList.joinToString(", ").ifEmpty { "Active" }}\n")
                                stringBuilder.append("Content:\n${note.content}\n")
                                stringBuilder.append("-----------------------------------------\n\n")
                            }
                        }

                        appendNotesSection("ACTIVE NOTES", activeNotes)
                        appendNotesSection("ARCHIVED NOTES", archivedNotes)
                        appendNotesSection("TRASHED NOTES", trashedNotes)

                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            BufferedWriter(OutputStreamWriter(outputStream)).use { writer ->
                                writer.write(stringBuilder.toString())
                            }
                        }
                        Toast.makeText(context, "Notes exported successfully to device!", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section: Visual Prefs
            SettingsSectionTitle(title = "Appearance")
            
            SettingsToggleRow(
                title = "Dark Mode",
                subtitle = "Sleek and eye-friendly dark color palette",
                icon = Icons.Default.DarkMode,
                checked = isDarkMode,
                onCheckedChange = { viewModel.toggleDarkMode() },
                testTag = "settings_dark_mode_toggle"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Section: Layout
            SettingsSectionTitle(title = "Preferences")

            SettingsOptionRow(
                title = "Default Layout",
                subtitle = if (layoutStyle == LayoutStyle.GRID) "Grid layout" else "List layout",
                icon = Icons.Default.GridView,
                onClick = {
                    val nextStyle = if (layoutStyle == LayoutStyle.GRID) LayoutStyle.LIST else LayoutStyle.GRID
                    viewModel.setLayoutStyle(nextStyle)
                },
                testTag = "settings_layout_toggle"
            ) {
                Text(
                    text = if (layoutStyle == LayoutStyle.GRID) "GRID" else "LIST",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            SettingsOptionRow(
                title = "Default Sorting",
                subtitle = when (sortOption) {
                    SortOption.DATE_EDITED -> "Last modified first"
                    SortOption.DATE_CREATED -> "Date created first"
                    SortOption.ALPHABETICAL -> "Alphabetical order"
                },
                icon = Icons.Default.Sort,
                onClick = {
                    val nextSort = when (sortOption) {
                        SortOption.DATE_EDITED -> SortOption.DATE_CREATED
                        SortOption.DATE_CREATED -> SortOption.ALPHABETICAL
                        SortOption.ALPHABETICAL -> SortOption.DATE_EDITED
                    }
                    viewModel.setSortOption(nextSort)
                },
                testTag = "settings_sort_toggle"
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Change sort"
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Section: Backup
            SettingsSectionTitle(title = "Backup & Storage")

            SettingsOptionRow(
                title = "Export Notes to Device Storage",
                subtitle = "Saves all notes as a readable text backup on your device",
                icon = Icons.Default.SaveAlt,
                onClick = {
                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                    exportLauncher.launch("keep_notes_backup_$timestamp.txt")
                },
                testTag = "settings_export_button"
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = "Save file",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Section: About
            SettingsSectionTitle(title = "About Keep Notes")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "App logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Keep Notes",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    Text(
                        text = "A modern, ultra-fast, offline-first notes application designed with Material 3. Capture ideas, format notes, customize themes, and manage your tasks cleanly without clutter, ads, or logins.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Version",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "1.0.0 (Stable)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun SettingsOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    trailingContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        trailingContent()
    }
}
