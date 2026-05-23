package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MemoryItem
import com.example.ui.theme.*
import com.example.viewmodel.ChatMessage
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JarvisCockpitScreen(
    viewModel: MainViewModel,
    onMicClicked: () -> Unit,
    onStopSpeechClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab by viewModel.activeTab.collectAsState()
    val systemLogs by viewModel.systemLogs.collectAsState()
    val chatHistory by viewModel.chatHistory.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val speechState by viewModel.speechState.collectAsState()
    val voiceTranscript by viewModel.voiceTranscript.collectAsState()
    val memories by viewModel.memoryItems.collectAsState()

    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkCosmic,
        bottomBar = {
            JarvisBottomNavigation(
                activeTab = activeTab,
                onTabSelected = { viewModel.setActiveTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Ambient grid and multi-color mesh blurs for Frosted Glass depth
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Top-right soft Blue Mesh Blur
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2563EB).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = size.minDimension * 0.9f
                    ),
                    radius = size.minDimension * 0.9f,
                    center = Offset(size.width, 0f)
                )

                // Bottom-left soft Cyan Mesh Blur
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.minDimension * 0.8f
                    ),
                    radius = size.minDimension * 0.8f,
                    center = Offset(0f, size.height)
                )

                val gridSpacing = 60.dp.toPx()
                val lineAlpha = 0.03f
                val color = BlueHalo

                // Vertical lines
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = color,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f,
                        alpha = lineAlpha
                    )
                    x += gridSpacing
                }

                // Horizontal lines
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = color,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                        alpha = lineAlpha
                    )
                    y += gridSpacing
                }
            }

            // Screen Content Router
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(200))
                },
                label = "ScreenNavigation"
            ) { targetTab ->
                when (targetTab) {
                    "home" -> HomeScreen(
                        systemLogs = systemLogs,
                        speechState = speechState,
                        onMicClicked = onMicClicked,
                        viewModel = viewModel
                    )
                    "chat" -> ChatScreen(
                        chatHistory = chatHistory,
                        isThinking = isThinking,
                        onSendMessage = { prompt -> viewModel.sendMessage(prompt) },
                        viewModel = viewModel
                    )
                    "voice" -> VoiceScreen(
                        speechState = speechState,
                        voiceTranscript = voiceTranscript,
                        onMicClicked = onMicClicked,
                        onStopSpeech = onStopSpeechClicked,
                        isThinking = isThinking,
                        viewModel = viewModel
                    )
                    "memory" -> MemoryScreen(
                        memories = memories,
                        onAddMemory = { type, title, content -> viewModel.insertMemory(type, title, content) },
                        onToggleTask = { viewModel.toggleTask(it) },
                        onDeleteMemory = { viewModel.deleteMemory(it) },
                        onClearMemory = { viewModel.clearAllMemory() }
                    )
                    "business" -> BusinessScreen(
                        memories = memories,
                        onShortcutClicked = { prompt ->
                            viewModel.setActiveTab("chat")
                            viewModel.sendMessage(prompt)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun JarvisBottomNavigation(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    Surface(
        color = DeepNavySec.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, GlassBorderWhite),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("navigation_bar")
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Default.Dashboard,
                label = "COCKPIT",
                isActive = activeTab == "home",
                onClick = { onTabSelected("home") }
            )
            NavItem(
                icon = Icons.Default.Forum,
                label = "CHAT AI",
                isActive = activeTab == "chat",
                onClick = { onTabSelected("chat") }
            )
            NavItem(
                icon = Icons.Default.Hearing,
                label = "VOICE",
                isActive = activeTab == "voice",
                onClick = { onTabSelected("voice") }
            )
            NavItem(
                icon = Icons.Default.Memory,
                label = "MEMORY",
                isActive = activeTab == "memory",
                onClick = { onTabSelected("memory") }
            )
            NavItem(
                icon = Icons.Default.BusinessCenter,
                label = "BIZ MATRIX",
                isActive = activeTab == "business",
                onClick = { onTabSelected("business") }
            )
        }
    }
}

@Composable
fun NavItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isActive) BlueHalo.copy(alpha = 0.12f) else Color.Transparent
    val accentColor = if (isActive) BlueHalo else MutedSlate

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 14.dp)
            .testTag("nav_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
        }
    }
}

// ---------------- HOME SCREEN ----------------

@Composable
fun HomeScreen(
    systemLogs: List<String>,
    speechState: String,
    onMicClicked: () -> Unit,
    viewModel: MainViewModel
) {
    // Dynamic Chronometer State Engine
    var timeString by remember { mutableStateOf("00:00:00 --") }
    var dateString by remember { mutableStateOf("Syncing systems...") }

    LaunchedEffect(Unit) {
        val timeFormat = java.text.SimpleDateFormat("hh:mm:ss a", java.util.Locale.US)
        val dateFormat = java.text.SimpleDateFormat("EEEE, MMMM dd, yyyy", java.util.Locale.US)
        while (true) {
            val now = java.util.Date()
            timeString = timeFormat.format(now)
            dateString = dateFormat.format(now)
            kotlinx.coroutines.delay(1000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // High-tech Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SYS_STATUS: ONLINE",
                    color = GlowingEmerald,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "JARVIS COCKPIT",
                    color = HologramText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "CODENAME: JARVIS by AMIN AL NUR",
                    color = MutedSlate,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GlowingEmerald.copy(alpha = 0.15f))
                    .border(1.dp, GlowingEmerald, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(GlowingEmerald, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CORE STABLE",
                        color = GlowingEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Glassmorphic Chronology Board
        Surface(
            color = SurfaceMetal.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, GlassBorderWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "COSMIC TEMPORAL COORDINATE",
                        color = BlueHalo,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.75.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateString,
                        color = HologramText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "SYS CLOCK",
                        color = MutedSlate,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = timeString,
                        color = BlueHalo,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Interative Rotating Arc Reactor Core
        Box(
            modifier = Modifier
                .size(230.dp)
                .clickable { onMicClicked() }
                .testTag("arc_reactor_core"),
            contentAlignment = Alignment.Center
        ) {
            ArcReactorCanvas(speechState = speechState)
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Interact",
                    tint = BlueHalo,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "TAP CORE",
                    color = BlueHalo,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "TO SPEAK",
                    color = MutedSlate,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // System Telemetry Cards Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TelemetryCard(
                title = "ARC POWER",
                value = "100.0%",
                icon = Icons.Default.OfflineBolt,
                color = ArcOrange,
                modifier = Modifier.weight(1f)
            )
            TelemetryCard(
                title = "NEURAL CORES",
                value = "STABLE",
                icon = Icons.Default.Hub,
                color = BlueHalo,
                modifier = Modifier.weight(1f)
            )
            TelemetryCard(
                title = "MEM SCANNER",
                value = "ACTIVE",
                icon = Icons.Default.Memory,
                color = HologramBlue,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Tech Info Board
        Surface(
            color = SurfaceMetal.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, GlassBorderWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "SYSTEM METRICS OVERRIDE",
                    color = BlueHalo,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                MetricProgressRow(label = "Synaptic Congruence", progress = 0.94f)
                MetricProgressRow(label = "Gemini Core Load", progress = 0.14f)
                MetricProgressRow(label = "TextToSpeech Synthesis", progress = 0.75f)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Diagnostics Scrolling Board
        Text(
            text = "DIAGNOSTIC LOG PROTOCOL",
            color = BlueHalo.copy(alpha = 0.8f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            letterSpacing = 1.2.sp
        )
        
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, GlassBorderWhite),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                reverseLayout = false
            ) {
                items(systemLogs) { log ->
                    Text(
                        text = "> $log",
                        color = if (log.contains("Failure") || log.contains("error")) WarningRed else MutedSlate,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun MetricProgressRow(label: String, progress: Float) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = HologramText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("${(progress * 100).toInt()}%", color = BlueHalo, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = progress,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = BlueHalo,
            trackColor = BlueHalo.copy(alpha = 0.1f)
        )
    }
}

@Composable
fun TelemetryCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceMetal.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, GlassBorderWhite),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                color = color,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = title,
                color = MutedSlate,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun ArcReactorCanvas(speechState: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "ReactorAnim")
    
    // Rotating Angles
    val angleInner by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angleInner"
    )

    val angleOuter by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angleOuter"
    )

    // Glowing scales depending on SpeechState
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (speechState) {
                    "LISTENING" -> 500
                    "SPEAKING" -> 700
                    "THINKING" -> 300
                    else -> 2000
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val color = when (speechState) {
        "LISTENING" -> GlowingEmerald
        "THINKING" -> ArcOrange
        "SPEAKING" -> BlueHalo
        else -> BlueHalo
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, size.height / 2)
        val outerRadius = (size.minDimension / 2) * 0.9f * pulseScale
        val innerRadius = outerRadius * 0.7f
        val coreRadius = innerRadius * 0.45f

        // 1. Draw outermost background glow shadow
        drawCircle(
            color = color,
            radius = outerRadius,
            center = center,
            alpha = 0.03f
        )

        // 2. Draw outer rotating segmented ring
        drawArc(
            color = color,
            startAngle = angleOuter,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 25f), 0f)),
            size = Size(outerRadius * 2, outerRadius * 2),
            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
            alpha = 0.35f
        )
        drawArc(
            color = color,
            startAngle = angleOuter + 180f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 25f), 0f)),
            size = Size(outerRadius * 2, outerRadius * 2),
            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
            alpha = 0.35f
        )

        // 3. Draw Inner rotating thin segments
        drawArc(
            color = color,
            startAngle = angleInner,
            sweepAngle = 280f,
            useCenter = false,
            style = Stroke(width = 1.dp.toPx()),
            size = Size(innerRadius * 2, innerRadius * 2),
            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
            alpha = 0.25f
        )

        // 4. Draw node dots inside inner circle
        val nodeCount = 10
        for (i in 0 until nodeCount) {
            val nodeAngle = Math.toRadians((angleInner + (i * (360 / nodeCount)).toFloat()).toDouble())
            val x = center.x + (innerRadius * Math.cos(nodeAngle)).toFloat()
            val y = center.y + (innerRadius * Math.sin(nodeAngle)).toFloat()
            drawCircle(
                color = color,
                radius = 3.dp.toPx(),
                center = Offset(x, y),
                alpha = 0.8f
            )
        }

        // 5. Draw glowing core
        drawCircle(
            color = color,
            radius = coreRadius * 1.1f,
            center = center,
            alpha = 0.1f
        )
        drawCircle(
            color = if (speechState == "THINKING") color else HologramText,
            radius = coreRadius * 0.8f,
            center = center,
            alpha = 0.9f
        )
    }
}


// ---------------- CHAT SCREEN ----------------

@Composable
fun ChatScreen(
    chatHistory: List<ChatMessage>,
    isThinking: Boolean,
    onSendMessage: (String) -> Unit,
    viewModel: MainViewModel
) {
    var textState by remember { mutableStateOf("") }
    val listState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Chat Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Forum, contentDescription = null, tint = BlueHalo, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "NEURAL COGNITIVE LINK",
                    color = BlueHalo,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Conversational Mode",
                    color = HologramText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Message List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(listState)
            ) {
                chatHistory.forEach { chat ->
                    BubbleItem(chat)
                }

                if (isThinking) {
                    ThinkingBubbleItem()
                }

                // Autoscroll anchor
                LaunchedEffect(chatHistory.size, isThinking) {
                    listState.animateScrollTo(listState.maxValue)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Context Options for the User
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickChip(label = "Facebook ad copy generate করো") { textState = "Facebook ad copy generate করো" }
            QuickChip(label = "Write Python API") { textState = "Build a FastAPI POST endpoint in python with connection to PostgreSQL." }
            QuickChip(label = "ব্যবসা বাড়ার উপায়?") { textState = "বাংলাদেশে eCommerce এবং গার্মেন্টস ব্যবসা ভালো করার জন্য ৩টি আকর্ষণীয় আইডিয়া দাও।" }
            QuickChip(label = "English Practice") { textState = "Let's practice business English conversation, interview me." }
            QuickChip(label = "Tell me a fun developer joke") { textState = "Tell me a fun developer joke" }
        }

        // Input Console Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = textState,
                onValueChange = { textState = it },
                placeholder = { Text("Command JARVIS... (আদেশ করুন...)", color = MutedSlate, fontSize = 13.sp) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input")
                    .border(BorderStroke(1.dp, GlassBorderWhite), RoundedCornerShape(24.dp)),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = HologramText,
                    unfocusedTextColor = HologramText,
                    focusedContainerColor = SurfaceMetal.copy(alpha = 0.45f),
                    unfocusedContainerColor = SurfaceMetal.copy(alpha = 0.3f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (textState.trim().isNotEmpty()) {
                            onSendMessage(textState)
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            textState = ""
                        }
                    }
                ),
                maxLines = 4
            )

            Spacer(modifier = Modifier.width(10.dp))

            FloatingActionButton(
                onClick = {
                    if (textState.trim().isNotEmpty()) {
                        onSendMessage(textState)
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        textState = ""
                    }
                },
                containerColor = BlueHalo,
                contentColor = DarkCosmic,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun QuickChip(label: String, onClick: () -> Unit) {
    Surface(
        color = SurfaceMetal.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, GlassBorderWhite),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = BlueHalo,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun BubbleItem(chat: ChatMessage) {
    val isJarvis = chat.sender == "JARVIS"
    val align = if (isJarvis) Alignment.Start else Alignment.End
    val bg = if (isJarvis) SurfaceMetal.copy(alpha = 0.45f) else BlueHalo.copy(alpha = 0.12f)
    val textStyle = if (isJarvis) HologramText else BlueHalo
    val borderStroke = if (isJarvis) BorderStroke(1.dp, GlassBorderWhite) else BorderStroke(1.dp, GlassBorderCyan)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalAlignment = align
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isJarvis) Arrangement.Start else Arrangement.End,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            if (isJarvis) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = BlueHalo,
                    modifier = Modifier
                        .size(16.dp)
                        .alpha(0.6f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "JARVIS CORE",
                    color = BlueHalo.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "USER TERMINAL",
                    color = MutedSlate,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MutedSlate,
                    modifier = Modifier
                        .size(16.dp)
                        .alpha(0.6f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Surface(
            color = bg,
            border = borderStroke,
            shape = RoundedCornerShape(
                topStart = if (isJarvis) 4.dp else 16.dp,
                topEnd = if (isJarvis) 16.dp else 4.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            modifier = Modifier
                .widthIn(max = 300.dp)
                .testTag(if (isJarvis) "jarvis_message" else "user_message")
        ) {
            Box(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = chat.message,
                    color = textStyle,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun ThinkingBubbleItem() {
    val infiniteTransition = rememberInfiniteTransition(label = "ThinkingDots")
    val dotAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(400, delayMillis = 0), repeatMode = RepeatMode.Reverse),
        label = "dot1"
    )
    val dotAlpha2 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(400, delayMillis = 150), repeatMode = RepeatMode.Reverse),
        label = "dot2"
    )
    val dotAlpha3 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(400, delayMillis = 300), repeatMode = RepeatMode.Reverse),
        label = "dot3"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "JARVIS IS PROCESSING...",
            color = ArcOrange.copy(alpha = 0.8f),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            color = SurfaceMetal.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, ArcOrange.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
            modifier = Modifier.padding(2.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(6.dp).alpha(dotAlpha1).background(ArcOrange, CircleShape))
                Box(modifier = Modifier.size(6.dp).alpha(dotAlpha2).background(ArcOrange, CircleShape))
                Box(modifier = Modifier.size(6.dp).alpha(dotAlpha3).background(ArcOrange, CircleShape))
            }
        }
    }
}


// ---------------- VOICE SPEED CONSOLE ----------------

@Composable
fun VoiceScreen(
    speechState: String,
    voiceTranscript: String,
    onMicClicked: () -> Unit,
    onStopSpeech: () -> Unit,
    isThinking: Boolean,
    viewModel: MainViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Hearing,
            contentDescription = null,
            tint = BlueHalo,
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "SPEECH TRANSMISSION SYS",
            color = BlueHalo,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        
        Text(
            text = when (speechState) {
                "LISTENING" -> "Listening to command..."
                "SPEAKING" -> "Vocal Synthesis active"
                "THINKING" -> "Thinking. Please standby..."
                else -> "Speech Cockpit Offline"
            },
            color = if (speechState == "THINKING") ArcOrange else HologramText,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Large animated HUD Voice Node
        Box(
            modifier = Modifier
                .size(190.dp)
                .clickable {
                    if (speechState == "LISTENING" || speechState == "SPEAKING") {
                        onStopSpeech()
                    } else {
                        onMicClicked()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            VoiceSoundwaveCanvas(speechState = speechState)

            Box(
                modifier = Modifier
                    .size(85.dp)
                    .background(
                        if (speechState == "LISTENING") GlowingEmerald.copy(alpha = 0.2f)
                        else if (speechState == "THINKING") ArcOrange.copy(alpha = 0.2f)
                        else BlueHalo.copy(alpha = 0.2f),
                        CircleShape
                    )
                    .clip(CircleShape)
            ) {
                Icon(
                    imageVector = when (speechState) {
                        "LISTENING" -> Icons.Default.SettingsVoice
                        "SPEAKING" -> Icons.Default.VolumeUp
                        "THINKING" -> Icons.Default.Sync
                        else -> Icons.Default.MicNone
                    },
                    contentDescription = null,
                    tint = if (speechState == "LISTENING") GlowingEmerald else if (speechState == "THINKING") ArcOrange else BlueHalo,
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Subtitle/Transcription screen
        Surface(
            color = DeepNavySec.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, GlassBorderWhite),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 90.dp, max = 160.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (voiceTranscript.isNotEmpty()) "\"$voiceTranscript\""
                          else "Tap the button and speak. JARVIS will capture your voice, interpret with Gemini, and speak out dynamically in Bengali & English.",
                    color = if (voiceTranscript.isNotEmpty()) BlueHalo else MutedSlate,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Continuous Voice Assist Switch Card
        val liveAssistActive by viewModel.liveVoiceAssistActive.collectAsState()
        
        Surface(
            color = SurfaceMetal.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, GlassBorderWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE CONTINUOUS VOICE ASSIST",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mic reopens automatically to speak hands-free",
                        color = MutedSlate,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                
                Switch(
                    checked = liveAssistActive,
                    onCheckedChange = { viewModel.toggleLiveVoiceAssist() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BlueHalo,
                        checkedTrackColor = BlueHalo.copy(alpha = 0.3f),
                        uncheckedThumbColor = MutedSlate,
                        uncheckedTrackColor = Color.Transparent,
                        uncheckedBorderColor = MutedSlate
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = onMicClicked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (speechState == "LISTENING") GlowingEmerald else BlueHalo,
                    contentColor = DarkCosmic
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("action_mic")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (speechState == "LISTENING") "LISTENING..." else "START COGNITIVE MIC",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            if (speechState != "IDLE") {
                Button(
                    onClick = onStopSpeech,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarningRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("action_stop_voice")
                ) {
                    Text(
                        "HALT VOICE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceSoundwaveCanvas(speechState: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "WaveAnim")
    val phaseShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val color = when (speechState) {
        "LISTENING" -> GlowingEmerald
        "THINKING" -> ArcOrange
        "SPEAKING" -> BlueHalo
        else -> MutedSlate.copy(alpha = 0.3f)
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val centerY = height / 2

        // Draw multiple overlapping sine waves inside our HUD circle
        val amplitude = when (speechState) {
            "LISTENING" -> 40.dp.toPx()
            "SPEAKING" -> 50.dp.toPx()
            "THINKING" -> 15.dp.toPx()
            else -> 0.dp.toPx()
        }

        // Clip drawing to a circular bounds
        val radius = width / 2.3f

        if (speechState != "IDLE") {
            val pi = kotlin.math.PI.toFloat()
            // Draw 3 wave layers
            for (waveIndex in 0..2) {
                val path = androidx.compose.ui.graphics.Path()
                val freqMultiplier = 1f + waveIndex * 0.5f
                val phaseOffset = waveIndex * (pi / 3f)
                val strokeWidth = (3 - waveIndex).dp.toPx()
                val waveAlpha = 0.8f - waveIndex * 0.25f

                for (x in 0..width.toInt() step 5) {
                    // Window function to taper the edges nicely so the soundwave remains compact
                    val normX = x.toFloat() / width
                    val window = kotlin.math.sin(normX * pi) // 0 at edges, 1 at center

                    val y = centerY + amplitude * window * kotlin.math.sin(normX * 2f * pi * freqMultiplier + phaseShift + phaseOffset)

                    if (x == 0) {
                        path.moveTo(x.toFloat(), y)
                    } else {
                        path.lineTo(x.toFloat(), y)
                    }
                }

                drawPath(
                    path = path,
                    color = color,
                    alpha = waveAlpha,
                    style = Stroke(width = strokeWidth)
                )
            }
        }

        // Decorative outer boundary circle
        drawCircle(
            color = color,
            radius = radius,
            center = Offset(width / 2, height / 2),
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 20f), 0f)),
            alpha = 0.3f
        )
    }
}


// ---------------- MEMORY CONFIGURATION SCREEN ----------------

@Composable
fun MemoryScreen(
    memories: List<MemoryItem>,
    onAddMemory: (String, String, String) -> Unit,
    onToggleTask: (MemoryItem) -> Unit,
    onDeleteMemory: (Int) -> Unit,
    onClearMemory: () -> Unit
) {
    var titleState by remember { mutableStateOf("") }
    var contentState by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("preference") } // "preference", "business_info", "task"

    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Memory, contentDescription = null, tint = BlueHalo, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "SYNTROPIC MEMORY REGISTRY",
                    color = BlueHalo,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Long-Term Synapses",
                    color = HologramText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Add Memory Card Form
        Surface(
            color = SurfaceMetal.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, BlueHalo.copy(alpha = 0.15f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "INJECT NEW SYNAPTIC COGNITION",
                    color = BlueHalo,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Select Type Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemoryTypeSelector("PREFERENCE", active = selectedType == "preference") { selectedType = "preference" }
                    MemoryTypeSelector("BUSINESS INFO", active = selectedType == "business_info") { selectedType = "business_info" }
                    MemoryTypeSelector("TASK/ROUTINE", active = selectedType == "task") { selectedType = "task" }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = titleState,
                    onValueChange = { titleState = it },
                    label = { Text("Title / Parameter Name", color = MutedSlate) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = HologramText,
                        unfocusedTextColor = HologramText,
                        focusedBorderColor = BlueHalo,
                        unfocusedBorderColor = BlueHalo.copy(alpha = 0.2f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = contentState,
                    onValueChange = { contentState = it },
                    label = { Text("Information Content", color = MutedSlate) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_content_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = HologramText,
                        unfocusedTextColor = HologramText,
                        focusedBorderColor = BlueHalo,
                        unfocusedBorderColor = BlueHalo.copy(alpha = 0.2f)
                    ),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (titleState.trim().isNotEmpty() && contentState.trim().isNotEmpty()) {
                            onAddMemory(selectedType, titleState.trim(), contentState.trim())
                            titleState = ""
                            contentState = ""
                            keyboardController?.hide()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlueHalo,
                        contentColor = DarkCosmic
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_memory_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("INJECT Memory Segment", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Memory Listing Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAVED STORAGE MEMORIES",
                color = BlueHalo,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "CLEAR ALL",
                color = WarningRed,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onClearMemory() }
                    .padding(4.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Render Memories
        if (memories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No memory fragments found. DB clean.",
                    color = MutedSlate,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                memories.forEach { memory ->
                    MemoryItemRow(
                        item = memory,
                        onToggleChecked = { onToggleTask(memory) },
                        onDelete = { onDeleteMemory(memory.id) }
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun MemoryTypeSelector(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (active) BlueHalo.copy(alpha = 0.15f) else Color.Transparent,
        border = BorderStroke(1.dp, if (active) BlueHalo else BlueHalo.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (active) BlueHalo else MutedSlate,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun MemoryItemRow(
    item: MemoryItem,
    onToggleChecked: () -> Unit,
    onDelete: () -> Unit
) {
    @Suppress("DEPRECATION")
    Surface(
        color = SurfaceMetal.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, GlassBorderWhite),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.type == "task") {
                Checkbox(
                    checked = item.completed,
                    onCheckedChange = { onToggleChecked() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = GlowingEmerald,
                        uncheckedColor = BlueHalo.copy(alpha = 0.4f),
                        checkmarkColor = DarkCosmic
                    ),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                Icon(
                    imageVector = when (item.type) {
                        "preference" -> Icons.Default.Person
                        "business_info" -> Icons.Default.Business
                        "goal" -> Icons.Default.Adjust
                        else -> Icons.Default.Fingerprint
                    },
                    contentDescription = null,
                    tint = when (item.type) {
                        "preference" -> BlueHalo
                        "business_info" -> HologramBlue
                        else -> ArcOrange
                    },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.title,
                        color = if (item.completed) MutedSlate else HologramText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(BlueHalo.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.type.uppercase(),
                            color = BlueHalo,
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = item.content,
                    color = if (item.completed) MutedSlate else MutedSlate.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_memory_${item.id}")
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = WarningRed.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
            }
        }
    }
}


// ---------------- BUSINESS STRATEGY SCREEN ----------------

@Composable
fun BusinessScreen(
    memories: List<MemoryItem>,
    onShortcutClicked: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = BlueHalo, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "BANGLADESH BUSINESS ENGINE",
                    color = BlueHalo,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enterprise Strategy",
                    color = HologramText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Core business summaries based on memories
        val bFocus = memories.firstOrNull { it.type == "business_info" && it.title.contains("Focus", ignoreCase = true) }?.content
            ?: "eCommerce list not declared."
        val bGoal = memories.firstOrNull { it.type == "goal" }?.content ?: "Goal not setup."

        Surface(
            color = SurfaceMetal.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, GlassBorderWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Adjust, contentDescription = null, tint = ArcOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "INTELLIGENCE DEPLOYMENT RATIO",
                        color = ArcOrange,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Your Current Profile Setup:",
                    color = HologramText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Focus: $bFocus\nGoal: $bGoal",
                    color = MutedSlate,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = "Any prompts executed below automatically integrate this knowledge to contextually blueprint custom solutions.",
                    color = BlueHalo.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "JARVIS COCKPIT ACTION MATRICES",
            color = BlueHalo,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Matrix Cards
        BizStrategyShortcut(
            title = "Export-Import & RMG Blueprints",
            desc = "Generate strategic trade maps, shipping logs, and local RMG sourcing strategies tailored for Bangladesh garments.",
            icon = Icons.Outlined.ImportExport,
            onClick = {
                onShortcutClicked("বাংলাদেশের গার্মেন্টস এবং এক্সপোর্ট-ইমপোর্ট ব্যবসার জন্য একটি পূর্ণাঙ্গ সাপ্লাই চেন ও সোর্সিং স্ট্র্যাটেজি প্ল্যান তৈরি করে দাও।")
            }
        )

        BizStrategyShortcut(
            title = "Digital Marketing & Viral Ads Blueprint",
            desc = "Generate fully integrated Facebook Ad targeting parameters, budget matrixes, and viral Bengali copy designed for local shoppers.",
            icon = Icons.Outlined.Campaign,
            onClick = {
                onShortcutClicked("আমার গার্মেন্টস/eCommerce ব্যবসার জন্য একটি বাজেট ফ্রেন্ডলি ফেসবুক ও গুগল অ্যাড স্ট্র্যাটেজি তৈরি করো, যেন ২টা আকর্ষণীয় বাংলা অ্যাড কপি এবং ভাইরাল আইডিয়া থাকে।")
            }
        )

        BizStrategyShortcut(
            title = "Shopify & WooCommerce Operations",
            desc = "Generate system blueprints for fast locally responsive checkouts, cash on delivery (COD) setups, and local courier integrations.",
            icon = Icons.Outlined.Storefront,
            onClick = {
                onShortcutClicked("বাংলাদেশে শপিফাই এবং উ-কমার্স এর মাধ্যমে ক্যাশ অন ডেলিভারি (COD) নির্ভর ই-কমার্স ব্যবসা পরিচালনার সেরা অটোমেশন গাইডলাইন দাও।")
            }
        )

        BizStrategyShortcut(
            title = "Branding & Product Naming Matrix",
            desc = "Let JARVIS generate highly memorable futuristic names, packaging concepts, and legal registration steps.",
            icon = Icons.Outlined.Lightbulb,
            onClick = {
                onShortcutClicked("একটি নতুন প্রিমিয়াম ফ্যাশন ই-কমার্স ব্র্যান্ডের জন্য ৫টি অসাধারণ নাম, লোগোর ক্যালিগ্রাফি আইডিয়া এবং প্যাকেজিং কনসেপ্ট তৈরি করো।")
            }
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun BizStrategyShortcut(
    title: String,
    desc: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        color = SurfaceMetal.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, GlassBorderWhite),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(BlueHalo.copy(alpha = 0.1f), CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = BlueHalo, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = HologramText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = desc,
                    color = MutedSlate,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = BlueHalo.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
