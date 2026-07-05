package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GeminiHelper
import com.example.data.Note
import com.example.ui.NoteViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NoteColors = listOf(
    Pair("Default", null),
    Pair("Salmon Red", "#FFCDCD"),
    Pair("Peach Orange", "#FFE3D5"),
    Pair("Lemon Yellow", "#FFF3CD"),
    Pair("Mint Green", "#D1FAE5"),
    Pair("Ice Blue", "#CFFAFE"),
    Pair("Lavender Purple", "#F3E8FF"),
    Pair("Rose Pink", "#FCE7F3"),
    Pair("Warm Amber", "#FEF3C7"),
    Pair("Slate Gray", "#E2E8F0")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    noteId: Int,
    viewModel: NoteViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val isSystemDark = viewModel.isDarkMode.collectAsState().value

    // Loaded Note State
    var note by remember { mutableStateOf<Note?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf<String?>(null) }
    var isPinned by remember { mutableStateOf(false) }
    var isFavorite by remember { mutableStateOf(false) }
    var isArchived by remember { mutableStateOf(false) }

    // Flags to ensure we don't save before the note is fully loaded
    var isLoaded by remember { mutableStateOf(false) }

    // AI Drawer & Assistant state
    var showAiDrawer by remember { mutableStateOf(false) }
    var aiResponseText by remember { mutableStateOf("") }
    var isAiGenerating by remember { mutableStateOf(false) }
    val isGeminiAvailable = remember { GeminiHelper.isGeminiAvailable() }

    // Load note initially
    LaunchedEffect(noteId) {
        viewModel.getNoteById(noteId) { fetchedNote ->
            if (fetchedNote != null) {
                note = fetchedNote
                title = fetchedNote.title
                content = fetchedNote.content
                selectedColorHex = fetchedNote.colorHex
                isPinned = fetchedNote.isPinned
                isFavorite = fetchedNote.isFavorite
                isArchived = fetchedNote.isArchived
                isLoaded = true
            } else {
                Toast.makeText(context, "Note not found", Toast.LENGTH_SHORT).show()
                onBack()
            }
        }
    }

    // Debounced Auto-Save Mechanism (Waits 500ms after user stops typing)
    LaunchedEffect(title, content, selectedColorHex, isPinned, isFavorite, isArchived) {
        if (!isLoaded || note == null) return@LaunchedEffect
        delay(500) // 500ms debounce
        val currentNote = note ?: return@LaunchedEffect
        val updatedNote = currentNote.copy(
            title = title,
            content = content,
            colorHex = selectedColorHex,
            isPinned = isPinned,
            isFavorite = isFavorite,
            isArchived = isArchived,
            lastModifiedAt = System.currentTimeMillis()
        )
        viewModel.saveNote(updatedNote)
        note = updatedNote
    }

    // Compute UI background color based on Note's custom color & theme mode
    val defaultSurface = MaterialTheme.colorScheme.background
    val editorBackground = remember(selectedColorHex, isSystemDark) {
        if (selectedColorHex != null) {
            val baseColor = Color(android.graphics.Color.parseColor(selectedColorHex))
            if (isSystemDark) {
                // Blend with dark slate background for eye comfort
                Color(
                    red = baseColor.red * 0.18f + 0.1f,
                    green = baseColor.green * 0.18f + 0.1f,
                    blue = baseColor.blue * 0.18f + 0.12f,
                    alpha = 1.0f
                )
            } else {
                baseColor.copy(alpha = 0.85f)
            }
        } else {
            defaultSurface
        }
    }

    val onEditorBackground = if (selectedColorHex != null && !isSystemDark) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.onBackground
    }

    val scaffoldColor = if (selectedColorHex != null) editorBackground else MaterialTheme.colorScheme.background

    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.background(scaffoldColor),
        containerColor = scaffoldColor,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Save and go back",
                            tint = onEditorBackground
                        )
                    }
                },
                actions = {
                    if (note != null && !note!!.isTrashed) {
                        // Pin Toggle Action
                        IconButton(
                            onClick = { isPinned = !isPinned },
                            modifier = Modifier.testTag("editor_pin_button")
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Default.PushPin else Icons.Default.PushPin,
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else onEditorBackground.copy(alpha = 0.6f),
                                contentDescription = if (isPinned) "Unpin Note" else "Pin Note"
                            )
                        }

                        // Favorite Toggle Action
                        IconButton(
                            onClick = { isFavorite = !isFavorite },
                            modifier = Modifier.testTag("editor_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                tint = if (isFavorite) Color.Red else onEditorBackground.copy(alpha = 0.6f),
                                contentDescription = if (isFavorite) "Unfavorite Note" else "Favorite Note"
                            )
                        }

                        // Archive Toggle Action
                        IconButton(
                            onClick = { isArchived = !isArchived },
                            modifier = Modifier.testTag("editor_archive_button")
                        ) {
                            Icon(
                                imageVector = if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                tint = if (isArchived) MaterialTheme.colorScheme.secondary else onEditorBackground.copy(alpha = 0.6f),
                                contentDescription = if (isArchived) "Unarchive Note" else "Archive Note"
                            )
                        }

                        // More Action Menu
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.testTag("editor_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Options",
                                    tint = onEditorBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Copy Note Content") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        clipboardManager.setText(AnnotatedString(content))
                                        Toast.makeText(context, "Note copied to clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share Note") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_SUBJECT, title)
                                            putExtra(Intent.EXTRA_TEXT, "$title\n\n$content")
                                            type = "text/plain"
                                        }
                                        val shareIntent = Intent.createChooser(sendIntent, "Share note via")
                                        context.startActivity(shareIntent)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate Note") },
                                    leadingIcon = { Icon(Icons.Default.ContentPaste, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        note?.let {
                                            viewModel.duplicateNote(it)
                                            Toast.makeText(context, "Note duplicated", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move to Trash") },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        note?.let {
                                            viewModel.moveToTrash(it)
                                            Toast.makeText(context, "Moved to Trash", Toast.LENGTH_SHORT).show()
                                            onBack()
                                        }
                                    }
                                )
                            }
                        }
                    } else if (note != null && note!!.isTrashed) {
                        // Restore Action
                        IconButton(
                            onClick = {
                                viewModel.restoreFromTrash(note!!)
                                Toast.makeText(context, "Note restored", Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = "Restore",
                                tint = onEditorBackground
                            )
                        }

                        // Delete Permanently
                        IconButton(
                            onClick = {
                                viewModel.deletePermanently(note!!)
                                Toast.makeText(context, "Note deleted permanently", Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = "Delete permanently",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        if (note == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    // Last Edited Indicator
                    val formattedDate = remember(note!!.lastModifiedAt) {
                        val sdf = SimpleDateFormat("MMM d, yyyy, h:mm a", Locale.getDefault())
                        sdf.format(Date(note!!.lastModifiedAt))
                    }
                    Text(
                        text = "Last edited: $formattedDate",
                        fontSize = 11.sp,
                        color = onEditorBackground.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Note Color Picker Carousel
                    if (!note!!.isTrashed) {
                        Text(
                            text = "Card Theme Color",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = onEditorBackground.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(NoteColors) { (colorName, hex) ->
                                val optionColor = if (hex == null) {
                                    if (isSystemDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                } else {
                                    Color(android.graphics.Color.parseColor(hex))
                                }
                                val isSelected = selectedColorHex == hex

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(optionColor)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else onEditorBackground.copy(
                                                alpha = 0.2f
                                            ),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorHex = hex }
                                        .testTag("color_picker_$colorName"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hex == null) {
                                        Icon(
                                            imageVector = Icons.Default.FormatColorReset,
                                            contentDescription = "Reset color",
                                            tint = if (isSystemDark) Color.White.copy(alpha = 0.6f) else Color.Black.copy(
                                                alpha = 0.6f
                                            ),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title Text Field
                    BasicTextField(
                        value = title,
                        onValueChange = { if (isLoaded && !note!!.isTrashed) title = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("editor_title_input"),
                        textStyle = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = onEditorBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            if (title.isEmpty()) {
                                Text(
                                    text = "Title",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onEditorBackground.copy(alpha = 0.3f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Content Text Field
                    BasicTextField(
                        value = content,
                        onValueChange = { if (isLoaded && !note!!.isTrashed) content = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(min = 200.dp)
                            .testTag("editor_content_input"),
                        textStyle = TextStyle(
                            fontSize = 16.sp,
                            color = onEditorBackground.copy(alpha = 0.9f),
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            if (content.isEmpty()) {
                                Text(
                                    text = "Start writing your thoughts...",
                                    fontSize = 16.sp,
                                    color = onEditorBackground.copy(alpha = 0.3f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    Spacer(modifier = Modifier.height(60.dp)) // Spacer for footer content
                }

                // Bottom Stats & Gemini Assistant Action Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(scaffoldColor)
                        .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                ) {
                    HorizontalDivider(color = onEditorBackground.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Word & Character count
                        val wordCount = remember(content) {
                            if (content.trim().isEmpty()) 0 else content.split("\\s+".toRegex()).size
                        }
                        val charCount = content.length

                        Text(
                            text = "$wordCount words  •  $charCount characters",
                            fontSize = 12.sp,
                            color = onEditorBackground.copy(alpha = 0.6f)
                        )

                        // Gemini AI Floating Action Button (Only show if not trashed)
                        if (!note!!.isTrashed) {
                            Button(
                                onClick = {
                                    if (content.trim().isEmpty()) {
                                        Toast.makeText(context, "Write some content first before requesting AI features!", Toast.LENGTH_LONG).show()
                                    } else {
                                        showAiDrawer = true
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("editor_ai_assistant_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text("AI Assistant", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Slide up sheet for Gemini AI Response
                if (showAiDrawer) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f))
                            .clickable { if (!isAiGenerating) showAiDrawer = false }
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .clickable(enabled = false) {}, // Prevent closing when tapping inside the card
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                                    .navigationBarsPadding(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text("Keep Notes AI Assistant", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    }
                                    IconButton(
                                        onClick = { showAiDrawer = false },
                                        enabled = !isAiGenerating
                                    ) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close AI panel")
                                    }
                                }

                                if (!isGeminiAvailable) {
                                    // Notice about API Key setup
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(16.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Gemini Key Not Configured",
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Configure your GEMINI_API_KEY inside the Secrets panel of Google AI Studio or .env file to enable smart AI text actions.",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                } else {
                                    // AI Action items
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Action 1: Summarize
                                        Button(
                                            onClick = {
                                                isAiGenerating = true
                                                aiResponseText = ""
                                                scope.launch {
                                                    val resp = GeminiHelper.generateContent(
                                                        prompt = "Write a highly concise summary of the following note (1-2 sentences): \n\n$content",
                                                        systemInstruction = "You are a professional, helpful assistant designed to write clean, short summaries of private user notes."
                                                    )
                                                    aiResponseText = resp ?: "Failed to generate summary."
                                                    isAiGenerating = false
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = !isAiGenerating,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                                            contentPadding = PaddingValues(8.dp)
                                        ) {
                                            Text("Summarize", fontSize = 12.sp)
                                        }

                                        // Action 2: Grammar
                                        Button(
                                            onClick = {
                                                isAiGenerating = true
                                                aiResponseText = ""
                                                scope.launch {
                                                    val resp = GeminiHelper.generateContent(
                                                        prompt = "Correct all spelling, grammar, and improve the writing style of this note. Keep the original structure intact: \n\n$content",
                                                        systemInstruction = "You are an expert copywriter. Fix grammar, spelling errors, and polish user notes while retaining their complete intent."
                                                    )
                                                    aiResponseText = resp ?: "Failed to polish text."
                                                    isAiGenerating = false
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = !isAiGenerating,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                                            contentPadding = PaddingValues(8.dp)
                                        ) {
                                            Text("Fix Grammar", fontSize = 12.sp)
                                        }

                                        // Action 3: Suggest Title
                                        Button(
                                            onClick = {
                                                isAiGenerating = true
                                                aiResponseText = ""
                                                scope.launch {
                                                    val resp = GeminiHelper.generateContent(
                                                        prompt = "Generate 3 clean, clever, short title options based on this note content. Format them as simple numbered bullet points: \n\n$content",
                                                        systemInstruction = "You are a creative writer. Suggest short, engaging titles for user notes."
                                                    )
                                                    aiResponseText = resp ?: "Failed to suggest titles."
                                                    isAiGenerating = false
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            enabled = !isAiGenerating,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                                            contentPadding = PaddingValues(8.dp)
                                        ) {
                                            Text("Suggest Title", fontSize = 12.sp)
                                        }
                                    }

                                    // Display generation state or output
                                    if (isAiGenerating) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                            Text("Gemini is thinking...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    if (aiResponseText.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(16.dp)
                                                .heightIn(max = 200.dp)
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("AI Response:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                            Text(text = aiResponseText, fontSize = 14.sp)
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Action: Replace note content
                                            Button(
                                                onClick = {
                                                    content = aiResponseText
                                                    showAiDrawer = false
                                                    Toast.makeText(context, "Note content replaced!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Use Result", fontSize = 13.sp)
                                            }

                                            // Action: Append note content
                                            OutlinedButton(
                                                onClick = {
                                                    content = "$content\n\n=== AI Summary ===\n$aiResponseText"
                                                    showAiDrawer = false
                                                    Toast.makeText(context, "Appended to end of note!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Append", fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Note Editor Screen finished successfully
