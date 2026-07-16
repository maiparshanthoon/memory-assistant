package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.local.MemoryNote
import com.example.data.local.TodoTask
import com.example.ui.viewmodel.MemoryViewModel
import com.example.ui.viewmodel.ChatMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: MemoryViewModel) {
    val isLocked by viewModel.isLocked.collectAsState()
    val isPinEnabled by viewModel.isPinEnabled.collectAsState()

    if (isLocked && isPinEnabled) {
        PinLockScreen(viewModel)
    } else {
        AppContent(viewModel)
    }
}

@Composable
fun PinLockScreen(viewModel: MemoryViewModel) {
    var pinInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 400.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "App Locked",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Secure PIN Lock",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Enter your 4-digit PIN to access your personal memories.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    if (it.length <= 4 && it.all { char -> char.isDigit() }) {
                        pinInput = it
                        showError = false
                        if (it.length == 4) {
                            val success = viewModel.unlockApp(it)
                            if (!success) {
                                showError = true
                                pinInput = ""
                            }
                        }
                    }
                },
                label = { Text("PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = showError,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_field")
            )

            if (showError) {
                Text(
                    text = "Incorrect PIN! Please try again.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Help Hint
            Text(
                text = "Default setup PIN: 1234",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(viewModel: MemoryViewModel) {
    var currentTab by remember { mutableStateOf(0) } // 0: Dashboard, 1: Memories, 2: Tasks, 3: AI Assistant, 4: Settings
    val notes by viewModel.allNotes.collectAsState()
    val tasks by viewModel.allTasks.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar(
                modifier = Modifier.shadow(8.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(if (currentTab == 0) Icons.Filled.GridView else Icons.Outlined.GridView, "Dashboard") },
                    label = { Text("Home", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(if (currentTab == 1) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark, "Memories") },
                    label = { Text("Memories", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_memories")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(if (currentTab == 2) Icons.AutoMirrored.Filled.List else Icons.AutoMirrored.Filled.List, "Tasks") },
                    label = { Text("Tasks", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_tasks")
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(if (currentTab == 3) Icons.Filled.Psychology else Icons.Outlined.Psychology, "AI Assistant") },
                    label = { Text("AI Ask", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_ai")
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { currentTab = 4 },
                    icon = { Icon(if (currentTab == 4) Icons.Filled.Settings else Icons.Outlined.Settings, "Settings") },
                    label = { Text("Settings", fontSize = 11.sp) },
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> DashboardScreen(viewModel, onNavigateToTab = { currentTab = it })
                1 -> MemoriesScreen(viewModel)
                2 -> TodoScreen(viewModel)
                3 -> AssistantScreen(viewModel)
                4 -> SettingsScreen(viewModel)
            }
        }
    }
}

// ==========================================
// 1. DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(viewModel: MemoryViewModel, onNavigateToTab: (Int) -> Unit) {
    val notes by viewModel.allNotes.collectAsState()
    val tasks by viewModel.allTasks.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showQuickVoiceDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "P",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PERSONAL MEMORY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Good morning, Parshant",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Stats Panel
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatItem(
                        icon = Icons.Filled.CollectionsBookmark,
                        count = notes.size.toString(),
                        label = "Memories",
                        onClick = { onNavigateToTab(1) }
                    )
                    StatItem(
                        icon = Icons.AutoMirrored.Filled.List,
                        count = tasks.filter { !it.isCompleted }.size.toString(),
                        label = "Active Tasks",
                        onClick = { onNavigateToTab(2) }
                    )
                    StatItem(
                        icon = Icons.Filled.LocalMall,
                        count = notes.filter { note -> note.type == "SHOPPING" && !note.isBought }.size.toString(),
                        label = "To Buy",
                        onClick = { onNavigateToTab(1) }
                    )
                }
            }
        }

        // Quick Actions Grid Title
        item {
            Text(
                text = "Quick Creation Engine",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // Quick Actions Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(
                        title = "AI Speech Note",
                        desc = "Record voice & parse speech",
                        icon = Icons.Filled.Mic,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { showQuickVoiceDialog = true }
                    )
                    QuickActionCard(
                        title = "Visual Photo Memory",
                        desc = "Snap items or import",
                        icon = Icons.Filled.CameraAlt,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(1) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(
                        title = "OCR Scanned Docs",
                        desc = "Extract text from pages",
                        icon = Icons.Filled.DocumentScanner,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(1) }
                    )
                    QuickActionCard(
                        title = "Consult Assistant",
                        desc = "Chat & trigger commands",
                        icon = Icons.Filled.Psychology,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(3) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Recent Memories Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Pinned Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onNavigateToTab(1) }) {
                    Text("See All", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        val pinnedNotes = notes.filter { it.isPinned }
        if (pinnedNotes.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Pin notes to keep them visible at a glance.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            items(pinnedNotes.take(3)) { note ->
                DashboardNoteRow(note, viewModel)
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showQuickVoiceDialog) {
        QuickVoiceNoteDialog(viewModel = viewModel, onDismiss = { showQuickVoiceDialog = false })
    }
}

@Composable
fun StatItem(icon: ImageVector, count: String, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = count,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun QuickActionCard(
    title: String,
    desc: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
            .height(115.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color)
            }
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DashboardNoteRow(note: MemoryNote, viewModel: MemoryViewModel) {
    var showDetailsDialog by remember { mutableStateOf(false) }

    val cardBg = when (note.type) {
        "SHOPPING" -> Color(0xFFF2F6FC)
        "VOICE" -> Color(0xFFFCF2F7)
        "HOMEWORK" -> Color(0xFFF7F2FA)
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        onClick = { showDetailsDialog = true },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (note.type) {
                            "SHOPPING" -> Color(0xFFD3E3FD)
                            "VOICE" -> Color(0xFFF9DEDC)
                            "HOMEWORK" -> Color(0xFFE8DEF8)
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (note.type) {
                        "SHOPPING" -> Icons.Filled.LocalMall
                        "HOMEWORK" -> Icons.Filled.MenuBook
                        "VOICE" -> Icons.Filled.Mic
                        else -> Icons.Filled.Bookmark
                    },
                    contentDescription = null,
                    tint = when (note.type) {
                        "SHOPPING" -> Color(0xFF0B57D0)
                        "HOMEWORK" -> Color(0xFF6750A4)
                        "VOICE" -> Color(0xFFB3261E)
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = note.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.togglePin(note) }) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "Unpin",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (showDetailsDialog) {
        NoteDetailsDialog(note = note, viewModel = viewModel, onDismiss = { showDetailsDialog = false })
    }
}

// ==========================================
// 2. MEMORIES SCREEN (Notes List & Creation)
// ==========================================
@Composable
fun MemoriesScreen(viewModel: MemoryViewModel) {
    val notes by viewModel.allNotes.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val matchedIds by viewModel.matchedNoteIds.collectAsState()
    val aiSearchActive by viewModel.aiSearchActive.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showOcrScannerDialog by remember { mutableStateOf(false) }

    // Filter notes based on category, search, and AI matches
    val filteredNotes = notes.filter { note ->
        val matchesCategory = when (selectedCategory) {
            "All" -> !note.isArchived
            "Smart" -> note.type == "SMART" && !note.isArchived
            "Shopping" -> note.type == "SHOPPING" && !note.isArchived
            "Homework" -> note.type == "HOMEWORK" && !note.isArchived
            "Voice" -> note.type == "VOICE" && !note.isArchived
            "Archived" -> note.isArchived
            else -> true
        }

        val matchesSearch = if (matchedIds != null) {
            matchedIds!!.contains(note.id)
        } else if (searchQuery.isNotBlank()) {
            note.title.contains(searchQuery, ignoreCase = true) ||
                    note.description.contains(searchQuery, ignoreCase = true) ||
                    note.category.contains(searchQuery, ignoreCase = true) ||
                    note.tags.contains(searchQuery, ignoreCase = true) ||
                    (note.voiceText != null && note.voiceText.contains(searchQuery, ignoreCase = true))
        } else {
            true
        }

        matchesCategory && matchesSearch
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header with AI Search
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "My Digital Mind",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar with AI Assist Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("Search title, tag, store, subject...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.clearSearch() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_field")
                    )

                    // AI Search Button
                    IconButton(
                        onClick = { viewModel.performAISearch() },
                        enabled = searchQuery.isNotBlank() && !aiSearchActive,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("ai_search_btn")
                    ) {
                        if (aiSearchActive) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = "AI Search",
                                tint = if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
                
                if (matchedIds != null) {
                    Text(
                        text = "AI has filtered notes matching your search intent.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
            }

            // Categories horizontal scroller
            val categoriesList = listOf("All", "Smart", "Shopping", "Homework", "Voice", "Archived")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoriesList.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    InputChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Quick Scan Bar
            Card(
                onClick = { showOcrScannerDialog = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(imageVector = Icons.Filled.DocumentScanner, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Import Receipts, Bills or Labels to scan text via AI OCR",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Notes List
            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CollectionsBookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Memories Stored",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Create a note using the floating add action below or let the AI Assistant draft one for you.",
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredNotes) { note ->
                        NoteCard(note = note, viewModel = viewModel)
                    }
                }
            }
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = { showAddNoteDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_note_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Memory", tint = MaterialTheme.colorScheme.onPrimary)
        }
    }

    if (showAddNoteDialog) {
        AddNoteDialog(viewModel = viewModel, onDismiss = { showAddNoteDialog = false })
    }

    if (showOcrScannerDialog) {
        OcrScannerDialog(viewModel = viewModel, onDismiss = { showOcrScannerDialog = false })
    }
}

@Composable
fun NoteCard(note: MemoryNote, viewModel: MemoryViewModel) {
    var showDetailsDialog by remember { mutableStateOf(false) }

    val cardBg = when (note.type) {
        "SHOPPING" -> Color(0xFFF2F6FC)
        "VOICE" -> Color(0xFFFCF2F7)
        "HOMEWORK" -> Color(0xFFF7F2FA)
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        onClick = { showDetailsDialog = true },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Badges / Tags row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (note.type) {
                                "SHOPPING" -> Color(0xFFD3E3FD)
                                "VOICE" -> Color(0xFFF9DEDC)
                                "HOMEWORK" -> Color(0xFFE8DEF8)
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when (note.type) {
                            "SHOPPING" -> "AI Reminder"
                            "VOICE" -> "Voice + OCR"
                            "HOMEWORK" -> "Homework Scanned"
                            else -> note.type
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (note.type) {
                            "SHOPPING" -> Color(0xFF0B57D0)
                            "VOICE" -> Color(0xFFB3261E)
                            "HOMEWORK" -> Color(0xFF6750A4)
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (note.isPinned) {
                        Icon(Icons.Filled.PushPin, "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    }
                    if (note.isFavorite) {
                        Icon(Icons.Filled.Favorite, "Favorite", tint = Color(0xFFF43F5E), modifier = Modifier.size(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title & Description
            Text(
                text = note.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = note.description,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            // Shopping metadata pre-views
            if (note.type == "SHOPPING" && note.price != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${note.price}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF0B57D0)
                    )
                    Text(
                        text = if (note.isBought) "Bought" else "Pending",
                        fontSize = 10.sp,
                        color = if (note.isBought) Color(0xFF137333) else Color(0xFFB25E00)
                    )
                }
            }

            // Subject Tag for homework
            if (note.type == "HOMEWORK" && !note.homeworkSubject.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF6750A4).copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(note.homeworkSubject, fontSize = 9.sp, color = Color(0xFF6750A4), fontWeight = FontWeight.Bold)
                }
            }

            // Location hint
            if (!note.reminderLocation.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, "Location", tint = Color(0xFFB3261E), modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = note.reminderLocation,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showDetailsDialog) {
        NoteDetailsDialog(note = note, viewModel = viewModel, onDismiss = { showDetailsDialog = false })
    }
}

// ==========================================
// 3. TO-DO MANAGER SCREEN (Task List)
// ==========================================
@Composable
fun TodoScreen(viewModel: MemoryViewModel) {
    val tasks by viewModel.allTasks.collectAsState()
    var selectedTaskType by remember { mutableStateOf("DAILY") } // "DAILY", "WEEKLY", "MONTHLY"
    var showAddTaskDialog by remember { mutableStateOf(false) }

    val filteredTasks = tasks.filter { it.type == selectedTaskType }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(modifier = Modifier.padding(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 8.dp)) {
                Text(
                    text = "To-Do Manager",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Track your routines, goals, and recurring lists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }

            // Scrollable selector for tasks type
            TabRow(
                selectedTabIndex = when (selectedTaskType) {
                    "DAILY" -> 0
                    "WEEKLY" -> 1
                    "MONTHLY" -> 2
                    else -> 0
                }
            ) {
                Tab(
                    selected = selectedTaskType == "DAILY",
                    onClick = { selectedTaskType = "DAILY" },
                    text = { Text("Daily Tasks") }
                )
                Tab(
                    selected = selectedTaskType == "WEEKLY",
                    onClick = { selectedTaskType = "WEEKLY" },
                    text = { Text("Weekly") }
                )
                Tab(
                    selected = selectedTaskType == "MONTHLY",
                    onClick = { selectedTaskType = "MONTHLY" },
                    text = { Text("Monthly") }
                )
            }

            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No Tasks Assigned", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Text(
                            "Add a task to check off or ask the AI to map tasks out for you.",
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredTasks) { task ->
                        TaskRow(task = task, viewModel = viewModel)
                    }
                }
            }
        }

        // FAB to Add Task
        FloatingActionButton(
            onClick = { showAddTaskDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_task_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Task", tint = MaterialTheme.colorScheme.onPrimary)
        }
    }

    if (showAddTaskDialog) {
        AddTaskDialog(viewModel = viewModel, onDismiss = { showAddTaskDialog = false })
    }
}

@Composable
fun TaskRow(task: TodoTask, viewModel: MemoryViewModel) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { viewModel.toggleTaskCompleted(task) },
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("task_title_${task.id}")
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            
            // Priority Tag
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (task.priority) {
                            "HIGH" -> MaterialTheme.colorScheme.tertiaryContainer
                            "MEDIUM" -> Color(0xFFFFF1C5)
                            else -> Color(0xFFE6F4EA)
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = task.priority,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (task.priority) {
                        "HIGH" -> MaterialTheme.colorScheme.tertiary
                        "MEDIUM" -> Color(0xFFB25E00)
                        else -> Color(0xFF137333)
                    }
                )
            }

            IconButton(onClick = { viewModel.deleteTask(task) }) {
                Icon(Icons.Filled.Delete, "Delete", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ==========================================
// 4. AI ASSISTANT CHAT SCREEN
// ==========================================
@Composable
fun AssistantScreen(viewModel: MemoryViewModel) {
    val chatHistory by viewModel.chatHistory.collectAsState()
    val loading by viewModel.assistantLoading.collectAsState()
    var inputMsg by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    // Scroll to bottom on updates
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            listState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI Mind Companion",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Direct commands execute live on your DB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = { viewModel.clearChat() }) {
                    Icon(Icons.Filled.Refresh, "Clear chat", tint = MaterialTheme.colorScheme.primary)
                }
            }

            // Quick command action suggestions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetPromptChip("Create shopping note: Apple TV", onSelect = { inputMsg = it })
                PresetPromptChip("Remind me to study Chemistry homework", onSelect = { inputMsg = it })
                PresetPromptChip("Show unfinished tasks", onSelect = { inputMsg = it })
                PresetPromptChip("List notes about shoes", onSelect = { inputMsg = it })
            }

            // Chat Messages list
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(chatHistory) { msg ->
                    ChatBubble(msg = msg)
                }
                if (loading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Thinking...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Input Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputMsg,
                    onValueChange = { inputMsg = it },
                    placeholder = { Text("Ask or give command...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (inputMsg.isNotBlank() && !loading) {
                            viewModel.sendAssistantMessage(inputMsg)
                            inputMsg = ""
                            keyboardController?.hide()
                        }
                    }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("assistant_input")
                )

                IconButton(
                    onClick = {
                        if (inputMsg.isNotBlank() && !loading) {
                            viewModel.sendAssistantMessage(inputMsg)
                            inputMsg = ""
                            keyboardController?.hide()
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun PresetPromptChip(text: String, onSelect: (String) -> Unit) {
    SuggestionChip(
        onClick = { onSelect(text) },
        label = { Text(text, fontSize = 11.sp) },
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.sender == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 0.dp,
                bottomEnd = if (isUser) 0.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = msg.text,
                    fontSize = 13.sp,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ==========================================
// 5. SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(viewModel: MemoryViewModel) {
    val isPinEnabled by viewModel.isPinEnabled.collectAsState()
    val appPin by viewModel.appPin.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val context = LocalContext.current

    var pinInput by remember { mutableStateOf(appPin) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Preferences",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Configure backup, sync and device security.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // PIN Lock Config Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Secure PIN Lock", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Lock app contents upon opening", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = isPinEnabled,
                            onCheckedChange = { viewModel.togglePinSecurity(it, pinInput) },
                            modifier = Modifier.testTag("pin_switch")
                        )
                    }

                    if (isPinEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                if (it.length <= 4 && it.all { char -> char.isDigit() }) {
                                    pinInput = it
                                    viewModel.togglePinSecurity(true, it)
                                }
                            },
                            label = { Text("4-Digit PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.lockApp() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Lock App Now")
                        }
                    }
                }
            }
        }

        // Cloud Sync Backup Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Secure Cloud Sync", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Auto-backup notes, PDF homework, audio recordings, and to-do lists in end-to-end encrypted storage.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Status: ${if (syncState.isSyncing) "Syncing..." else "Synced"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (syncState.isSyncing) MaterialTheme.colorScheme.primary else Color(0xFF10B981)
                            )
                            syncState.lastSyncedTime?.let {
                                Text(
                                    text = "Last Synced: ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it))}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.triggerCloudSync() },
                            enabled = !syncState.isSyncing,
                            modifier = Modifier.testTag("sync_btn")
                        ) {
                            if (syncState.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Sync Now", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = syncState.status,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }

        // API Key Status Card
        item {
            val hasApiKey = remember { com.example.BuildConfig.GEMINI_API_KEY.isNotEmpty() && com.example.BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY" }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("AI Engine Credentials", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (hasApiKey) Color(0xFF10B981) else Color(0xFFEF4444))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasApiKey) "GEMINI_API_KEY Linked" else "GEMINI_API_KEY Missing",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasApiKey) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "The personal assistant uses Google Gemini 3.5 Flash. Insert your API key in the AI Studio Secrets panel to activate voice summaries, OCR, and smart searches.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

// ==========================================
// AUXILIARY DIALOGS & POPUPS
// ==========================================

// --- NOTE DETAILS DIALOG ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailsDialog(note: MemoryNote, viewModel: MemoryViewModel, onDismiss: () -> Unit) {
    var isPlaying by remember { mutableStateOf(false) }
    var playProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (playProgress < 1f) {
                delay(100)
                playProgress += 0.05f
            }
            isPlaying = false
            playProgress = 0f
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header action icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(note.type, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { viewModel.togglePin(note) }) {
                            Icon(
                                imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = "Pin Note",
                                tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleFavorite(note) }) {
                            Icon(
                                imageVector = if (note.isFavorite) Icons.Filled.Favorite else Icons.Outlined.Favorite,
                                contentDescription = "Favorite Note",
                                tint = if (note.isFavorite) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleArchive(note) }) {
                            Icon(
                                imageVector = if (note.isArchived) Icons.Filled.Unarchive else Icons.Outlined.Archive,
                                contentDescription = "Archive Note",
                                tint = if (note.isArchived) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            viewModel.deleteNote(note)
                            onDismiss()
                        }) {
                            Icon(Icons.Filled.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = note.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = SimpleDateFormat("MMMM dd, yyyy - HH:mm", Locale.getDefault()).format(Date(note.dateCreated)),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = note.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Optional Voice Summary or Speech Conversion Block
                if (!note.voiceText.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF59E0B).copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Mic, "Voice note text", tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Speech-to-Text Transcription", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFF59E0B))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(note.voiceText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                        }
                    }
                }

                // Optional audio playback bar
                if (!note.audioPath.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { isPlaying = !isPlaying }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                                    contentDescription = "Play voice note",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Voice Memo Recording", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                LinearProgressIndicator(
                                    progress = { playProgress },
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Optional Product Photo Preview
                if (note.imageUrls.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Attached Media", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
                    // Coil image viewer
                    AsyncImage(
                        model = note.imageUrls,
                        contentDescription = "Attached photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    )
                }

                // Shopping specs card
                if (note.type == "SHOPPING") {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981).copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Shopping Memory Specs", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF10B981))
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Price:", fontSize = 11.sp)
                                Text("$${note.price ?: "0.00"}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF10B981))
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Store Name:", fontSize = 11.sp)
                                Text(note.storeName ?: "Any", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Bought Status:", fontSize = 11.sp)
                                TextButton(
                                    onClick = { viewModel.toggleBoughtStatus(note) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(20.dp)
                                ) {
                                    Text(
                                        text = if (note.isBought) "MARK PENDING" else "MARK BOUGHT",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (note.isBought) Color(0xFFEF4444) else Color(0xFF10B981)
                                    )
                                }
                            }
                        }
                    }
                }

                // Homework specs
                if (note.type == "HOMEWORK") {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF4F46E5).copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth()
                        ) {
                            Text("Homework Folder Details", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF4F46E5))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Subject Folder: ${note.homeworkSubject ?: "General"}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (!note.homeworkPdfPath.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.PictureAsPdf, "PDF", tint = Color.Red, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Attachment: Chemistry_Exam_Review.pdf", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }

                // Location based reminder alert trigger
                if (!note.reminderLocation.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val context = LocalContext.current
                    Button(
                        onClick = {
                            Toast.makeText(context, "Location proximity matched! Proximity notification triggered for: ${note.reminderLocation}", Toast.LENGTH_LONG).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simulate GPS Proximity Arrival")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}

// --- ADD NOTE DIALOG ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNoteDialog(viewModel: MemoryViewModel, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personal") }
    var type by remember { mutableStateOf("SMART") } // SMART, SHOPPING, HOMEWORK, VOICE
    
    // Shopping fields
    var priceInput by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("") }
    
    // Homework fields
    var homeworkSubject by remember { mutableStateOf("") }

    // Image upload simulation
    var attachedImgUrl by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Draft Memory Card", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                // Type Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val types = listOf("SMART", "SHOPPING", "HOMEWORK")
                    types.forEach { t ->
                        val selected = type == t
                        ElevatedFilterChip(
                            selected = selected,
                            onClick = { type = t },
                            label = { Text(t, fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Write your thoughts...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )

                // Category select
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. Study, Shopping)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Conditional fields based on type
                if (type == "SHOPPING") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it },
                            label = { Text("Price ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = storeName,
                            onValueChange = { storeName = it },
                            label = { Text("Store Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f)
                        )
                    }
                }

                if (type == "HOMEWORK") {
                    OutlinedTextField(
                        value = homeworkSubject,
                        onValueChange = { homeworkSubject = it },
                        label = { Text("Subject (e.g. Biology, Chemistry)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Attach Image Simulation Button (Presets)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Attach Photo Preset:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    SuggestionChip(
                        onClick = { attachedImgUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff" },
                        label = { Text("Running Shoes", fontSize = 10.sp) }
                    )
                }

                if (attachedImgUrl.isNotBlank()) {
                    Text("✓ Photo Attached!", color = Color(0xFF10B981), fontSize = 11.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                viewModel.saveNote(
                                    MemoryNote(
                                        title = title,
                                        description = description,
                                        type = type,
                                        category = category,
                                        price = priceInput.toDoubleOrNull(),
                                        storeName = storeName.takeIf { it.isNotBlank() },
                                        homeworkSubject = homeworkSubject.takeIf { it.isNotBlank() },
                                        imageUrls = attachedImgUrl,
                                        dateCreated = System.currentTimeMillis(),
                                        dateUpdated = System.currentTimeMillis()
                                    )
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// --- ADD TASK DIALOG ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(viewModel: MemoryViewModel, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("DAILY") } // DAILY, WEEKLY, MONTHLY
    var priority by remember { mutableStateOf("MEDIUM") } // LOW, MEDIUM, HIGH

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Schedule To-Do Task", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Type select
                Text("Routine Schedule Interval:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val intervals = listOf("DAILY", "WEEKLY", "MONTHLY")
                    intervals.forEach { i ->
                        FilterChip(
                            selected = type == i,
                            onClick = { type = i },
                            label = { Text(i, fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Priority select
                Text("Task Priority Weight:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val priorities = listOf("LOW", "MEDIUM", "HIGH")
                    priorities.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                viewModel.saveTask(
                                    TodoTask(
                                        title = title,
                                        description = description,
                                        type = type,
                                        priority = priority,
                                        dateCreated = System.currentTimeMillis()
                                    )
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Schedule")
                    }
                }
            }
        }
    }
}

// --- QUICK VOICE NOTE DIALOG ---
@Composable
fun QuickVoiceNoteDialog(viewModel: MemoryViewModel, onDismiss: () -> Unit) {
    val isRecording by viewModel.isRecording.collectAsState()
    val seconds by viewModel.recordingSeconds.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var showParsedResult by remember { mutableStateOf(false) }
    var parsedDetails by remember { mutableStateOf<Map<String, Any?>?>(null) }
    var speechTranscriptText by remember { mutableStateOf("") }

    val presets = listOf(
        "Buy this laptop next Friday from Reliance Digital. Budget ₹60,000",
        "Remind me to study math homework folder tomorrow at 5 PM",
        "Pick up chemistry homework assignment review sheet"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("AI Voice Record & Parse", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                if (!showParsedResult) {
                    Text(
                        text = "Press record to dictate. Or click a voice preset below to simulate immediate NLU parsing.",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    // Audio Recording Visual Feedback
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(
                                if (isRecording) Color(0xFFEF4444).copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            )
                            .clickable {
                                if (isRecording) {
                                    speechTranscriptText = viewModel.stopRecording(presets[0])
                                    // Parse immediately
                                    viewModel.parseVoiceSpeech(speechTranscriptText) {
                                        parsedDetails = it
                                        showParsedResult = true
                                    }
                                } else {
                                    viewModel.startRecording()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = "Record microphone",
                            tint = if (isRecording) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    if (isRecording) {
                        Text(
                            text = "Recording Active: ${seconds}s",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    } else {
                        Text("Tap to Record Speech", fontWeight = FontWeight.Bold)
                    }

                    Divider()

                    Text("Simulate Presets (NLU Parsing):", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    presets.forEach { text ->
                        OutlinedButton(
                            onClick = {
                                speechTranscriptText = text
                                viewModel.parseVoiceSpeech(text) {
                                    parsedDetails = it
                                    showParsedResult = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    // Show parsed NLU structures
                    Text("AI NLU Parsing Summary", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    
                    Text("Speech Transcript: \"$speechTranscriptText\"", fontSize = 12.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)

                    parsedDetails?.let { details ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Extracted Schema Fields:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                details.forEach { (key, value) ->
                                    if (value != null && value.toString().isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(key.replaceFirstChar { it.uppercase() } + ":", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text(value.toString(), fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showParsedResult = false }, modifier = Modifier.weight(1f)) {
                            Text("Re-record")
                        }
                        Button(
                            onClick = {
                                parsedDetails?.let { details ->
                                    val isShopping = details["category"].toString().uppercase().contains("SHOPPING") || details["storeName"] != null
                                    viewModel.saveNote(
                                        MemoryNote(
                                            title = details["title"]?.toString() ?: "Voice Memory",
                                            description = details["description"]?.toString() ?: speechTranscriptText,
                                            voiceText = speechTranscriptText,
                                            audioPath = "simulated_audio_url_path.aac",
                                            type = if (isShopping) "SHOPPING" else "VOICE",
                                            category = details["category"]?.toString() ?: "Personal",
                                            price = (details["price"] as? Number)?.toDouble(),
                                            storeName = details["storeName"]?.toString(),
                                            reminderLocation = details["storeName"]?.toString(),
                                            priority = details["priority"]?.toString() ?: "MEDIUM",
                                            dateCreated = System.currentTimeMillis(),
                                            dateUpdated = System.currentTimeMillis()
                                        )
                                    )
                                }
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Confirm & Save")
                        }
                    }
                }
            }
        }
    }
}

// --- OCR SCANNER DIALOG ---
@Composable
fun OcrScannerDialog(viewModel: MemoryViewModel, onDismiss: () -> Unit) {
    val ocrProgress by viewModel.ocrProgress.collectAsState()
    val ocrResult by viewModel.ocrResult.collectAsState()
    val context = LocalContext.current

    // Preset Image selection
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var documentTitle by remember { mutableStateOf("") }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                selectedBitmap = bitmap
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("AI Document OCR Scanner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                if (ocrResult == null) {
                    Text(
                        text = "Extract structured text from physical notes, receipts, and book sheets using Gemini Multimodal vision.",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Gallery", fontSize = 11.sp)
                        }

                        // Preset receipts trigger
                        Button(
                            onClick = {
                                selectedBitmap = BitmapFactory.decodeResource(
                                    context.resources,
                                    android.R.drawable.ic_menu_report_image
                                )
                                documentTitle = "Receipt_Supermarket"
                                Toast.makeText(context, "Preset Document loaded. Extract text now.", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mock Receipt", fontSize = 11.sp)
                        }
                    }

                    selectedBitmap?.let {
                        Text("✓ Image Loaded successfully.", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        
                        OutlinedTextField(
                            value = documentTitle,
                            onValueChange = { documentTitle = it },
                            label = { Text("Document Label Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = { viewModel.extractTextFromImage(it) },
                            enabled = !ocrProgress,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (ocrProgress) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("Run AI OCR Extraction")
                            }
                        }
                    }
                } else {
                    // OCR Successful
                    Text("OCR Scanned Output", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState())) {
                            Text(ocrResult!!, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.clearOcrResult() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear")
                        }
                        Button(
                            onClick = {
                                viewModel.saveNote(
                                    MemoryNote(
                                        title = if (documentTitle.isNotBlank()) documentTitle else "OCR Document Scanned",
                                        description = ocrResult!!,
                                        type = "SMART",
                                        category = "Documents Scanned",
                                        dateCreated = System.currentTimeMillis(),
                                        dateUpdated = System.currentTimeMillis()
                                    )
                                )
                                viewModel.clearOcrResult()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save as Note")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}
