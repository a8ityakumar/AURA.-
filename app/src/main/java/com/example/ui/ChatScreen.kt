package com.example.ui

import android.util.Log
import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.pressFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.ChatMessage
import com.example.data.database.ChatSession
import com.example.data.database.SourceInfo
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import android.net.Uri
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.PathFillType
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    authViewModel: AuthViewModel,
    onResetOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeMessages by viewModel.currentMessages.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.currentSessionId.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val apiKeyError by viewModel.apiKeyError.collectAsStateWithLifecycle()
    val isDevMode by viewModel.isDevMode.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val isAnalyzingImages by viewModel.isAnalyzingImages.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val listState = rememberLazyListState()

    var showEditProfile by remember { mutableStateOf(false) }
    var activeFullscreenImagePath by remember { mutableStateOf<String?>(null) }

    // Auto-scroll to the bottom when new messages arrive - fast snap in mock mode
    LaunchedEffect(activeMessages.size) {
        if (activeMessages.isNotEmpty()) {
            if (isDevMode) {
                listState.scrollToItem(activeMessages.size - 1) // Snap instantly for max performance!
            } else {
                listState.animateScrollToItem(activeMessages.size - 1)
            }
        }
    }

    if (showEditProfile) {
        EditProfileScreen(
            viewModel = authViewModel,
            onBack = { showEditProfile = false },
            onResetOnboarding = {
                showEditProfile = false
                onResetOnboarding()
            }
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.7f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = Color(0xFF070707),
                    drawerShape = RoundedCornerShape(0.dp), // Crisp minimal layout
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(280.dp)
                        .border(
                            BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                            shape = RoundedCornerShape(0.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        // Header
                        Text(
                            text = "AURA.",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                fontSize = 20.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))

                        // Full-width New Chat Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .pressFeedback {
                                    viewModel.startNewSession()
                                    scope.launch { drawerState.close() }
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Chat",
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "New Chat",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // RECENTS Section Header
                        Text(
                            text = "RECENTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // Recents list with premium empty state
                        Box(
                            modifier = Modifier.weight(1f)
                        ) {
                            if (sessions.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No chats yet",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White.copy(alpha = 0.3f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Start a new conversation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.2f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(sessions, key = { it.id }) { session ->
                                        val isSelected = session.id == activeSessionId
                                        SessionItem(
                                            title = session.title,
                                            isSelected = isSelected,
                                            onSelect = {
                                                viewModel.selectSession(session.id)
                                                scope.launch { drawerState.close() }
                                            },
                                            onDelete = {
                                                viewModel.deleteSession(session.id)
                                            },
                                            modifier = Modifier.testTag("session_item_${session.id}")
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Profile Card
                        currentUser?.let { user ->
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.08f),
                                thickness = 1.dp,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0F0F0F))
                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .pressFeedback {
                                        scope.launch { drawerState.close() }
                                        showEditProfile = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("sidebar_profile_row")
                            ) {
                                if (!user.photoUrl.isNullOrEmpty()) {
                                    var hasLoadError by remember(user.photoUrl) { mutableStateOf(false) }
                                    if (hasLoadError) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(Color.White.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val initial = (user.displayName ?: user.email).take(1).uppercase()
                                            Text(
                                                text = initial,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    } else {
                                        AsyncImage(
                                            model = user.photoUrl,
                                            contentDescription = "Profile Picture",
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            onError = {
                                                hasLoadError = true
                                            }
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val initial = (user.displayName ?: user.email).take(1).uppercase()
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName ?: user.email.substringBefore("@"),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = user.email,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = Color.White.copy(alpha = 0.4f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Full width Sign Out button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .background(Color(0xFF0F0F0F), shape = RoundedCornerShape(10.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
                                .clickable {
                                    scope.launch {
                                        drawerState.close()
                                        authViewModel.logout()
                                    }
                                }
                                .testTag("btn_logout"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign Out",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            },
        content = {
            Scaffold(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black),
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black)
                            .then(if (LocalInspectionMode.current || isDevMode) Modifier else Modifier.statusBarsPadding())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Open Archive",
                                    tint = Color.White
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "AURA.",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    fontSize = 18.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = { viewModel.startNewSession() },
                                modifier = Modifier.testTag("header_new_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "New Chat",
                                    tint = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                        
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black)
                            .then(if (LocalInspectionMode.current || isDevMode) Modifier else Modifier.navigationBarsPadding())
                            .imePadding()
                    ) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.05f),
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val context = LocalContext.current
                        val currentUid = currentUser?.uid
                        val isReal = authViewModel.isRealFirebase
                        InteractionArea(
                            isGenerating = isGenerating,
                            onSendMessage = { text, imageUris ->
                                viewModel.sendMessage(
                                    text = text,
                                    imageUris = imageUris,
                                    context = context,
                                    uid = currentUid,
                                    isRealFirebase = isReal
                                )
                            },
                            onFocusGained = {
                                scope.launch {
                                    if (activeMessages.isNotEmpty()) {
                                        listState.animateScrollToItem(activeMessages.size - 1)
                                    }
                                }
                            }
                        )
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(Color.Black)
                ) {
                    if (apiKeyError != null && !isDevMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F0F0F), RoundedCornerShape(12.dp))
                                .padding(20.dp)
                                .align(Alignment.Center)
                        ) {
                            Text(
                                text = "AURA. CONFIGURATION REQUIRED",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = apiKeyError ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.6f),
                                lineHeight = 20.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.toggleDevMode()
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "LAUNCH LOCAL WORKSPACE",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.Black
                                )
                            }
                        }
                    } else if (activeMessages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            
                            Text(
                                text = "AURA.",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = Color.White
                            )
                            
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Ask AURA. anything.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.5f),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.weight(1.2f))

                            // Suggestions Header
                            Text(
                                text = "SUGGESTIONS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.align(Alignment.Start).padding(start = 4.dp, bottom = 12.dp)
                            )

                            // 4 elegant Suggestion chips with responsive labels
                            data class SuggestionItem(val label: String, val prompt: String)
                            val suggestions = listOf(
                                SuggestionItem("Improve idea", "Improve my idea"),
                                SuggestionItem("Explain", "Explain something"),
                                SuggestionItem("Plan day", "Plan my day"),
                                SuggestionItem("Search web", "Search current info")
                            )
                            val configuration = LocalConfiguration.current
                            val columns = if (configuration.screenWidthDp < 360) 1 else 2

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                suggestions.chunked(columns).forEach { rowChips ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowChips.forEach { suggestion ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .heightIn(min = 54.dp)
                                                    .background(Color(0xFF0F0F0F), shape = RoundedCornerShape(16.dp))
                                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                                    .clickable {
                                                        viewModel.sendMessage(suggestion.prompt)
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                                    .testTag("suggestion_chip_${suggestion.label}"),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = suggestion.label,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        fontSize = 14.sp
                                                    ),
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (columns > 1 && rowChips.size < columns) {
                                            repeat(columns - rowChips.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(activeMessages, key = { it.id }) { message ->
                                MessageItem(
                                    content = message.content,
                                    role = message.role,
                                    sources = message.getSources(),
                                    imagePath = message.imagePath,
                                    onImageClick = { path -> activeFullscreenImagePath = path },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            
                            if (isGenerating) {
                                item(key = "generating") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp, horizontal = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(Color.White, RoundedCornerShape(3.dp))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isSearching) {
                                                    "Checking sources…"
                                                } else if (isAnalyzingImages) {
                                                    "Analyzing images…"
                                                } else {
                                                    "Thinking…"
                                                },
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 13.sp
                                                ),
                                                color = Color.White.copy(alpha = 0.5f)
                                            )
                                        }
                                        
                                        // Three subtle fading dots for premium typing indication
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 14.dp)
                                        ) {
                                            repeat(3) { index ->
                                                val infiniteTransition = rememberInfiniteTransition(label = "dots")
                                                val alpha by infiniteTransition.animateFloat(
                                                    initialValue = 0.2f,
                                                    targetValue = 1f,
                                                    animationSpec = infiniteRepeatable(
                                                        animation = tween(600, delayMillis = index * 150),
                                                        repeatMode = RepeatMode.Reverse
                                                    ),
                                                    label = "alpha"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .background(Color.White.copy(alpha = alpha), RoundedCornerShape(2.dp))
                                                )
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
    )
}

if (activeFullscreenImagePath != null) {
    Dialog(
        onDismissRequest = { activeFullscreenImagePath = null },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { activeFullscreenImagePath = null },
            contentAlignment = Alignment.Center
        ) {
            val file = File(activeFullscreenImagePath!!)
            AsyncImage(
                model = if (file.exists()) file else activeFullscreenImagePath!!,
                contentDescription = "Fullscreen Image",
                modifier = Modifier.fillMaxSize(0.95f),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
            
            // Close button at top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(24.dp)
                    .size(40.dp)
                    .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                    .clickable { activeFullscreenImagePath = null },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Close screen",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
}

@Composable
fun SessionItem(
    title: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
            )
            .pressFeedback { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
        
        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Delete Session",
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            modifier = Modifier
                .size(16.dp)
                .pressFeedback { onDelete() }
        )
    }
}

sealed interface ParsedElement {
    data class H1(val text: String) : ParsedElement
    data class H2(val text: String) : ParsedElement
    data class H3(val text: String) : ParsedElement
    data class H4(val text: String) : ParsedElement
    data class Bullet(val text: String) : ParsedElement
    data class Numbered(val number: String, val text: String) : ParsedElement
    data class Body(val text: String) : ParsedElement
}

fun parseMarkdown(content: String): List<ParsedElement> {
    val lines = content.split("\n")
    val elements = mutableListOf<ParsedElement>()
    for (line in lines) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("#### ") -> {
                elements.add(ParsedElement.H4(trimmed.substring(5)))
            }
            trimmed.startsWith("### ") -> {
                elements.add(ParsedElement.H3(trimmed.substring(4)))
            }
            trimmed.startsWith("## ") -> {
                elements.add(ParsedElement.H2(trimmed.substring(3)))
            }
            trimmed.startsWith("# ") -> {
                elements.add(ParsedElement.H1(trimmed.substring(2)))
            }
            trimmed.startsWith("- ") -> {
                elements.add(ParsedElement.Bullet(trimmed.substring(2)))
            }
            trimmed.startsWith("* ") -> {
                elements.add(ParsedElement.Bullet(trimmed.substring(2)))
            }
            trimmed.matches(Regex("""^\d+\.\s+.*""")) -> {
                val index = trimmed.indexOf(".")
                val number = trimmed.substring(0, index + 1)
                val text = trimmed.substring(index + 1).trim()
                elements.add(ParsedElement.Numbered(number, text))
            }
            else -> {
                elements.add(ParsedElement.Body(line))
            }
        }
    }
    return elements
}

fun buildFormattedString(text: String): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val boldStart = text.indexOf("**", cursor)
            if (boldStart == -1) {
                append(text.substring(cursor))
                break
            }
            append(text.substring(cursor, boldStart))
            
            val boldEnd = text.indexOf("**", boldStart + 2)
            if (boldEnd == -1) {
                append(text.substring(boldStart))
                break
            }
            
            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                append(text.substring(boldStart + 2, boldEnd))
            }
            cursor = boldEnd + 2
        }
    }
}

@Composable
fun MessageItem(
    content: String,
    role: String,
    sources: List<SourceInfo> = emptyList(),
    imagePath: String? = null,
    onImageClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isUser = role == "user"
    val textColor = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.9f) else Color.White

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = LinearOutSlowInEasing),
        label = "message_fade"
    )
    val translationY by animateFloatAsState(
        targetValue = if (isVisible) 0f else 16f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "message_slide"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                this.translationY = translationY
            }
            .padding(vertical = 12.dp)
            .testTag(if (isUser) "user_message" else "assistant_message")
    ) {
        // Header label
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUser) "[USER]" else "[AURA.]",
                style = MaterialTheme.typography.labelLarge,
                color = if (isUser) MaterialTheme.colorScheme.primary else Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        if (!imagePath.isNullOrBlank()) {
            val paths = imagePath.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (paths.size == 1) {
                val singlePath = paths[0]
                val file = File(singlePath)
                Box(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(12.dp))
                        .height(180.dp)
                        .width(240.dp)
                        .background(Color(0xFF0F0F0F))
                        .clickable { onImageClick(singlePath) }
                ) {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                            .data(if (file.exists()) file else singlePath)
                            .size(320, 240) // Request optimized thumbnail dimension for list scrolling
                            .crossfade(true)
                            .build(),
                        contentDescription = "Message Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                }
            } else if (paths.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    paths.forEach { path ->
                        val file = File(path)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(8.dp))
                                .size(100.dp)
                                .background(Color(0xFF0F0F0F))
                                .clickable { onImageClick(path) }
                        ) {
                            AsyncImage(
                                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                    .data(if (file.exists()) file else path)
                                    .size(160, 160) // Request optimized smaller thumbnail dimension for list scrolling
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Message Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }

        if (isUser) {
            Text(
                text = buildFormattedString(content),
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
                lineHeight = 22.sp,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val elements = remember(content) {
                val pStart = System.currentTimeMillis()
                val parsed = parseMarkdown(content)
                val pDuration = System.currentTimeMillis() - pStart
                Log.i("AURA_PERFORMANCE", "Message markdown parsed in ${pDuration}ms (length: ${content.length})")
                parsed
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                elements.forEach { element ->
                    when (element) {
                        is ParsedElement.H1 -> {
                            Text(
                                text = buildFormattedString(element.text),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 30.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                        }
                        is ParsedElement.H2 -> {
                            Text(
                                text = buildFormattedString(element.text),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                            )
                        }
                        is ParsedElement.H3 -> {
                            Text(
                                text = buildFormattedString(element.text),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        is ParsedElement.H4 -> {
                            Text(
                                text = buildFormattedString(element.text),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        is ParsedElement.Bullet -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = buildFormattedString(element.text),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        is ParsedElement.Numbered -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = element.number,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = buildFormattedString(element.text),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        is ParsedElement.Body -> {
                            if (element.text.isNotBlank()) {
                                Text(
                                    text = buildFormattedString(element.text),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
        if (!isUser && sources.isNotEmpty()) {
            val uniqueSources = remember(sources) { sources.distinctBy { it.url.lowercase().trim() } }
            if (uniqueSources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Sources",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    uniqueSources.forEach { source ->
                        val qTitle = source.title.trim()
                        val qUrl = source.url.trim()
                        
                        val isExchangeRate = qTitle.contains("ExchangeRate-API", ignoreCase = true) || qUrl.contains("exchangerate", ignoreCase = true)
                        
                        val brandName = if (isExchangeRate) {
                            "ExchangeRate-API"
                        } else {
                            val cleanHost = try {
                                val uri = java.net.URI(qUrl)
                                val host = uri.host ?: ""
                                host.removePrefix("www.").removePrefix("m.")
                            } catch (e: Exception) {
                                ""
                            }
                            
                            when {
                                cleanHost.contains("cbse.gov.in", ignoreCase = true) || cleanHost.contains("cbse.nic.in", ignoreCase = true) -> "Official CBSE Website"
                                cleanHost.contains("developer.android.com", ignoreCase = true) -> "Android Developers Blog"
                                cleanHost.contains("google.com", ignoreCase = true) -> "Google"
                                cleanHost.contains("wikipedia.org", ignoreCase = true) -> "Wikipedia"
                                cleanHost.contains("reuters.com", ignoreCase = true) -> "Reuters"
                                cleanHost.contains("bloomberg.com", ignoreCase = true) -> "Bloomberg"
                                cleanHost.contains("github.com", ignoreCase = true) -> "GitHub"
                                cleanHost.isNotBlank() -> {
                                    cleanHost.split(".")
                                        .filter { it != "com" && it != "org" && it != "net" && it != "edu" && it != "gov" && it != "co" && it != "in" && it != "us" && it != "uk" }
                                        .joinToString(" ") { part ->
                                            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.US) else it.toString() }
                                        }
                                }
                                else -> "Google Search Result"
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    try {
                                        if (qUrl.isNotBlank()) {
                                            uriHandler.openUri(qUrl)
                                        }
                                    } catch (e: Exception) {
                                        // Handle gracefully
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "•  $brandName",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractionArea(
    isGenerating: Boolean,
    onSendMessage: (String, List<Uri>) -> Unit,
    modifier: Modifier = Modifier,
    onFocusGained: () -> Unit = {}
) {
    var inputText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun createTempImageUri(ctx: Context): Uri? {
        return try {
            val tempFile = File(ctx.cacheDir, "temp_camera_${System.currentTimeMillis()}.jpg")
            tempFile.createNewFile()
            androidx.core.content.FileProvider.getUriForFile(
                ctx,
                "${ctx.packageName}.fileprovider",
                tempFile
            )
        } catch (e: Exception) {
            null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraUri?.let { uri ->
                var isTooLarge = false
                try {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                        val sizeInBytes = afd.length
                        if (sizeInBytes > 15 * 1024 * 1024) { // 15MB limit
                            isTooLarge = true
                        }
                    }
                } catch (e: Exception) {
                    // Ignore
                }
                if (isTooLarge) {
                    android.widget.Toast.makeText(context, "Image too large. Please select a smaller image.", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    if (selectedImageUris.size >= 5) {
                        android.widget.Toast.makeText(context, "You can attach up to 5 images at once.", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        selectedImageUris = selectedImageUris + uri
                    }
                }
            }
        } else {
            android.widget.Toast.makeText(context, "User cancelled camera", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            try {
                val uri = createTempImageUri(context)
                if (uri != null) {
                    tempCameraUri = uri
                    cameraLauncher.launch(uri)
                } else {
                    android.widget.Toast.makeText(context, "Failed to initialize camera capture.", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Failed to initialize camera capture.", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else {
            android.widget.Toast.makeText(context, "Camera permission denied.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) {
            android.widget.Toast.makeText(context, "User cancelled image picker", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            val validUris = mutableListOf<Uri>()
            var hasTooLarge = false
            var hasUnsupported = false
            var limitExceeded = false

            for (uri in uris) {
                if (selectedImageUris.size + validUris.size >= 5) {
                    limitExceeded = true
                    break
                }

                val mimeType = context.contentResolver.getType(uri)
                if (mimeType == null || !mimeType.startsWith("image/")) {
                    hasUnsupported = true
                    continue
                }

                var isTooLarge = false
                try {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                        val sizeInBytes = afd.length
                        if (sizeInBytes > 15 * 1024 * 1024) { // 15MB limit
                            isTooLarge = true
                        }
                    }
                } catch (e: Exception) {
                    // Ignore
                }

                if (isTooLarge) {
                    hasTooLarge = true
                } else {
                    validUris.add(uri)
                }
            }

            if (limitExceeded || uris.size + selectedImageUris.size > 5) {
                android.widget.Toast.makeText(context, "You can attach up to 5 images at once.", android.widget.Toast.LENGTH_SHORT).show()
            }
            if (hasUnsupported) {
                android.widget.Toast.makeText(context, "Unsupported file type. Please select images only.", android.widget.Toast.LENGTH_SHORT).show()
            }
            if (hasTooLarge) {
                android.widget.Toast.makeText(context, "Some images were too large (max 15MB).", android.widget.Toast.LENGTH_SHORT).show()
            }

            selectedImageUris = (selectedImageUris + validUris).take(5)
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            try {
                galleryLauncher.launch("image/*")
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Could not open image picker.", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else {
            android.widget.Toast.makeText(context, "Gallery permission denied.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun checkAndLaunchCamera() {
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        if (hasPermission) {
            try {
                val uri = createTempImageUri(context)
                if (uri != null) {
                    tempCameraUri = uri
                    cameraLauncher.launch(uri)
                } else {
                    android.widget.Toast.makeText(context, "Failed to initialize camera capture.", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Failed to initialize camera capture.", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    fun checkAndLaunchGallery() {
        val permissionNeeded = if (android.os.Build.VERSION.SDK_INT >= 33) {
            "android.permission.READ_MEDIA_IMAGES"
        } else {
            "android.permission.READ_EXTERNAL_STORAGE"
        }

        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            permissionNeeded
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            try {
                galleryLauncher.launch("image/*")
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Could not open image picker.", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else {
            galleryPermissionLauncher.launch(permissionNeeded)
        }
    }

    Column(modifier = modifier) {
        if (selectedImageUris.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedImageUris.forEach { uri ->
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F0F0F))
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Selected image preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        
                        // Clear attachment button
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(16.dp)
                                .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .pressFeedback { selectedImageUris = selectedImageUris.filter { it != uri } },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Remove image",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !isFocused) {
                            onFocusGained()
                        }
                        isFocused = focusState.isFocused
                    }
                    .border(
                        BorderStroke(
                            width = 1.dp,
                            color = if (isFocused) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f)
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("prompt_input"),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White
                ),
                placeholder = {
                    Text(
                        text = "ask me",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Light,
                        color = Color.White.copy(alpha = 0.3f)
                    )
                },
                leadingIcon = {
                    IconButton(
                        onClick = {
                            showAttachmentSheet = true
                        },
                        modifier = Modifier.testTag("attach_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Attach image",
                            tint = Color.White.copy(alpha = if (selectedImageUris.isNotEmpty()) 0.9f else 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                singleLine = false,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if ((inputText.isNotBlank() || selectedImageUris.isNotEmpty()) && !isGenerating) {
                            onSendMessage(inputText, selectedImageUris)
                            inputText = ""
                            selectedImageUris = emptyList()
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFF0F0F0F),
                    unfocusedContainerColor = Color(0xFF070707)
                ),
                shape = RoundedCornerShape(24.dp),
                trailingIcon = {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp)
                            .background(
                                if ((inputText.isNotBlank() || selectedImageUris.isNotEmpty()) && !isGenerating) Color.White else Color.White.copy(alpha = 0.03f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .pressFeedback(enabled = (inputText.isNotBlank() || selectedImageUris.isNotEmpty()) && !isGenerating) {
                                onSendMessage(inputText, selectedImageUris)
                                inputText = ""
                                selectedImageUris = emptyList()
                                keyboardController?.hide()
                            }
                            .testTag("send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Prompt",
                            tint = if ((inputText.isNotBlank() || selectedImageUris.isNotEmpty()) && !isGenerating) Color.Black else Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            )
        }
    }

    if (showAttachmentSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
            containerColor = Color(0xFF0C0C0C),
            contentColor = Color.White,
            scrimColor = Color.Black.copy(alpha = 0.6f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "ATTACH IMAGE",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .pressFeedback {
                            showAttachmentSheet = false
                            checkAndLaunchCamera()
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Take photo icon",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Take photo",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .pressFeedback {
                            showAttachmentSheet = false
                            checkAndLaunchGallery()
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Gallery icon",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Choose from gallery",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .pressFeedback {
                            showAttachmentSheet = false
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Cancel icon",
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Preview(name = "AURA Canvas", showBackground = true, showSystemUi = false)
@Composable
fun AuraCanvasPreview() {
    com.example.ui.theme.MyApplicationTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .size(380.dp, 750.dp)
                .background(Color.Black)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    // Simulated Menu bar with inline branding
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu Icon",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        
                        Spacer(modifier = Modifier.width(8.dp))

                         Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AURA.",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "INTELLIGENCE, SIMPLIFIED.",
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MessageItem(
                        content = "Analyze strategy and optimize rendering performance.",
                        role = "user"
                    )
                    MessageItem(
                        content = "Strategic model aligned. Fast response pipeline initialized. Extra status margins bypassed in isolated preview mode, keeping layout latency at absolute zero.",
                        role = "model"
                    )
                }

                InteractionArea(
                    isGenerating = false,
                    onSendMessage = { _, _ -> }
                )
            }
        }
    }
}
