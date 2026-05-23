package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiveComment
import com.example.data.LiveStream
import com.example.data.UserAccount
import com.example.ui.FloatingHeart
import com.example.ui.LiveViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveRoomScreen(
    viewModel: LiveViewModel,
    modifier: Modifier = Modifier
) {
    val stream by viewModel.currentStream.collectAsState()
    val comments by viewModel.currentComments.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val hearts by viewModel.hearts.collectAsState()

    var showShareSheet by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    
    // For comment/user moderation
    var showModDialog by remember { mutableStateOf(false) }
    var targetModUser by remember { mutableStateOf<String?>(null) }
    
    // Ban input details
    var banMinutes by remember { mutableStateOf(1) } // Default 1 min
    var banReason by remember { mutableStateOf("Normas de la comunidad") }

    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    if (stream == null) return

    val currentStream = stream!!

    // Auto-scroll comments to bottom
    val listState = rememberLazyListState()
    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            listState.scrollToItem(comments.size - 1)
        }
    }

    // Interactive backing gradient animations to simulate real TikTok video backdrop
    val infiniteTransition = rememberInfiniteTransition(label = "backdrop")
    val animatedShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backdrop_movement"
    )

    val backgroundBrush = when (currentStream.streamStyle) {
        1 -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2E0854).interpolate(Color(0xFF8E079D), animatedShift),
                DarkBg
            )
        )
        2 -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFCC185C).interpolate(Color(0xFF42021B), animatedShift),
                DarkBg
            )
        )
        3 -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF031640).interpolate(Color(0xFF003F5C), animatedShift),
                DarkBg
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0C191E).interpolate(Color(0xFF1E3C40), animatedShift),
                DarkBg
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            // Double-tap on screen generates hearts and likes! Nice TikTok detail
            .combinedClickable(
                onDoubleClick = {
                    viewModel.addLike()
                },
                onClick = { /* Idle dismisses keyboards usually */ }
            )
    ) {
        // Immersive Live Stream Gameplay / Video Simulator Background Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.15f),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = "Simulated Gameplay Direct",
                    tint = Color.White,
                    modifier = Modifier.size(100.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "REPRODUCIENDO DIRECTO DE FORMA INMERSIVA",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "TRANSMISIÓN COHESIVA • ELDEN RING",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        // TOP HEADER: Host Details and X button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Host Card
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Host Avatar
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF2D55)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentStream.hostUsername.take(2).uppercase(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${currentStream.hostUsername}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Verify check if applicable
                        if (currentStream.hostUsername == "MANUEL_MODS_GAMES" || currentStream.hostUsername.contains("gamer") || currentStream.hostUsername.contains("musica")) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verificado",
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = "${currentStream.viewerCount} espectadores",
                        color = Color.LightGray,
                        fontSize = 10.sp
                    )
                }

                // Follow Simulated Pill
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF2D55))
                        .clickable {
                            // Instant follow mock trigger
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Seguir",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            // Spectators listing simulation + X Close button
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Direct moderation click option on host user
                if (user?.isModerator == true || user?.username.equals("MANUEL_MODS_GAMES", ignoreCase = true)) {
                    IconButton(
                        onClick = {
                            targetModUser = currentStream.hostUsername
                            showModDialog = true
                        },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Moderar Host",
                            tint = Color(0xFF00E676)
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.exitLiveRoom() },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Salir del Live",
                        tint = Color.White
                    )
                }
            }
        }

        // FLOATING HEART LAYER OVERLAY
        FloatingHeartsOverlay(hearts = hearts)

        // CHAT TICKER SYSTEM (Bottom left overlay)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.75f)
                .padding(horizontal = 16.dp, vertical = 80.dp)
        ) {
            // TikTok style comment scroll box
            Box(
                modifier = Modifier
                    .height(200.dp)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(items = comments, key = { it.id }) { comment ->
                        CommentItemRow(
                            comment = comment,
                            onAuthorClick = { clickedAuthor ->
                                // Trigger moderation menu on click for admins
                                if (user?.isModerator == true || user?.username.equals("MANUEL_MODS_GAMES", ignoreCase = true)) {
                                    targetModUser = clickedAuthor
                                    showModDialog = true
                                }
                            }
                        )
                    }
                }
            }
        }

        // BOTTOM ACTION FOOTER (Comments bar, share, likes)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("live_footer"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Text input comment field
            OutlinedTextField(
                value = commentText,
                onValueChange = { commentText = it },
                placeholder = { Text("Di algo agradable...", color = Color.Gray, fontSize = 13.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Black.copy(alpha = 0.6f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.4f),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                shape = RoundedCornerShape(24.dp),
                trailingIcon = {
                    if (commentText.isNotBlank()) {
                        IconButton(onClick = {
                            viewModel.postComment(commentText)
                            commentText = ""
                            keyboardController?.hide()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Enviar",
                                tint = Color(0xFFFF2D55)
                            )
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = 50.dp)
                    .testTag("comment_input_live")
            )

            // Share (Compartir) Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { showShareSheet = true }
                    .testTag("share_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Reply, // Mirrored to serve as custom TikTok curving arrow
                    contentDescription = "Compartir",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Hearts Direct Clicker
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF2D55))
                    .clickable { viewModel.addLike() }
                    .testTag("direct_heart_like"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Me gusta",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // SHARE MODAL BOTTOM SHEET
        if (showShareSheet) {
            ShareBottomSheet(
                onDismiss = { showShareSheet = false },
                onShareConfirmed = { platformName ->
                    viewModel.simulateShare()
                    showShareSheet = false
                }
            )
        }

        // MODERATION OVERLAY ACTION DIALOG (Exclusively for moderators: verify, ban, delete account, close/delete live)
        if (showModDialog && targetModUser != null) {
            val target = targetModUser!!
            val allUsers by viewModel.allUsers.collectAsState()
            val activeTargetUserEntity = remember(target, allUsers) {
                allUsers.find { it.username == target }
            }

            AlertDialog(
                onDismissRequest = { showModDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, "Mod", tint = Color(0xFF00E676))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Moderación: @$target",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Como moderador o administrador, selecciona la sanción o acción administrativa para este perfil:",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )

                        // 1. Verify toggle button
                        Button(
                            onClick = {
                                viewModel.toggleVerification(target)
                                showModDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Verified, "Verify", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            val label = if (activeTargetUserEntity?.isVerified == true) "Quitar Verificación" else "Otorgar Verificado ✅"
                            Text(label, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        // Short Divider
                        Divider(color = Color.DarkGray)

                        // 2. Ban inputs section
                        Text("Configuración de Suspensión (Baneo):", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        
                        // Select duration options
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val durations = listOf(1 to "1m", 60 to "1h", 1440 to "1d", 0 to "Permanente")
                            durations.forEach { (mins, name) ->
                                val sel = banMinutes == mins
                                Button(
                                    onClick = { banMinutes = mins },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (sel) Color(0xFFFF2D55) else Color(0xFF333333)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = banReason,
                            onValueChange = { banReason = it },
                            label = { Text("Razón del baneo", color = Color.LightGray, fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                viewModel.banUserAccount(target, banMinutes, banReason)
                                showModDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Banear Usuario @$target", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        // 3. Danger Options: Delete account / Terminate Stream
                        Divider(color = Color.DarkGray)
                        Text("Acciones Extremas:", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Delete Stream if target is the host of this stream
                            if (target == currentStream.hostUsername) {
                                Button(
                                    onClick = {
                                        viewModel.deleteLivePermanently(currentStream.id)
                                        showModDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.DeleteForever, "Borrar", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("Eliminar Live", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }

                            // Delete entire User Profile ACCOUNT
                            Button(
                                onClick = {
                                    viewModel.deleteUserAccount(target)
                                    showModDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF424242)),
                                modifier = Modifier.weight(1f)
                             ) {
                                Icon(Icons.Default.Delete, "Borrar cuenta", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Borrar Perfil", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showModDialog = false }) {
                        Text("Cancelar", color = Color.LightGray)
                    }
                },
                containerColor = DarkSurfaceVariant
            )
        }
    }
}

@Composable
fun CommentItemRow(
    comment: LiveComment,
    onAuthorClick: (String) -> Unit
) {
    if (comment.isSystemMsg) {
        // System ticker format
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(DarkSurfaceVariant.copy(alpha = 0.8f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = comment.text,
                color = ElegantPurple,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        // Normal profile comment format
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable { onAuthorClick(comment.username) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Tiny name with verified marker check if predefined mods
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.username,
                    color = Color(0xFFF1C40F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (comment.username == "MANUEL_MODS_GAMES" || comment.username.contains("gamer") || comment.username.contains("musica")) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Verificado",
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                text = ": ${comment.text}",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

@Composable
fun FloatingHeartsOverlay(
    hearts: List<FloatingHeart>
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // Compute and draw each active floating heart upward along a wavy path
        hearts.forEach { heart ->
            key(heart.id) {
                // Use key-safe animations for each heart item
                val animatedProgress = remember { Animatable(0f) }

                LaunchedEffect(heart) {
                    // Animate from down (0) to top (1)
                    animatedProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(1800, easing = FastOutSlowInEasing)
                    )
                }

                val scaleProgress = animatedProgress.value
                if (scaleProgress < 1f) {
                    // Physics/Wobble simulation
                    val yTranslation = -scaleProgress * 500f // Move up to 500 pixels
                    val lateralWobble = kotlin.math.sin(scaleProgress * 12f) * 40f
                    val xTranslation = heart.startX + lateralWobble
                    // Fade out at the end
                    val alpha = (1f - scaleProgress).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .offset(x = xTranslation.dp, y = yTranslation.dp)
                            .alpha(alpha)
                            .scale(heart.scale * (1f + scaleProgress * 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = heart.color,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
    }
}

// Simple modifier helper to interpolate colors manually for simulated video background activity
fun Color.interpolate(to: Color, fraction: Float): Color {
    val r = this.red + (to.red - this.red) * fraction
    val g = this.green + (to.green - this.green) * fraction
    val b = this.blue + (to.blue - this.blue) * fraction
    return Color(red = r, green = g, blue = b, alpha = this.alpha)
}

@Composable
fun ShareBottomSheet(
    onDismiss: () -> Unit,
    onShareConfirmed: (String) -> Unit
) {
    val sharePlatforms = listOf(
        Triple("WhatsApp", Icons.Default.Call, Color(0xFF25D366)),
        Triple("Instagram", Icons.Default.CameraAlt, Color(0xFFE1306C)),
        Triple("Copiar Enlace", Icons.Default.Link, Color(0xFF7F8C8D)),
        Triple("Mensaje", Icons.Default.Sms, Color(0xFF3498DB))
    )

    // A beautiful mock bottom sheet
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            color = DarkSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clickable { /* no-op eat click */ }
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .size(40.dp, 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.DarkGray)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Enviar transmisión en vivo a:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceAround,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    sharePlatforms.forEach { (name, icon, color) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onShareConfirmed(name) }
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(color),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = name,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                name,
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar", color = Color.White)
                }
            }
        }
    }
}
