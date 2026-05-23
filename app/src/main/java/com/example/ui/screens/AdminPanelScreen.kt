package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiveStream
import com.example.data.UserAccount
import com.example.ui.LiveViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: LiveViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val users by viewModel.allUsers.collectAsState()
    val activeStreams by viewModel.activeStreams.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var currentTab by remember { mutableStateOf(0) } // 0 = Accounts, 1 = Active Transmissions

    val filteredUsers = remember(users, searchQuery) {
        users.filter { it.username.contains(searchQuery, ignoreCase = true) }
    }

    // Colors
    val tikTokPink = ElegantRedAccent
    val adminGreen = AdminGreen

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Panel de Control Administrativo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            "Operando como: @${currentUser?.username ?: "Moderador"}",
                            fontSize = 12.sp,
                            color = adminGreen
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkSurface
                )
            )
        },
        containerColor = DarkBg
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tabs Row
            TabRow(
                selectedTabIndex = currentTab,
                containerColor = DarkSurface,
                contentColor = Color.White,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[currentTab]),
                        color = tikTokPink
                    )
                }
            ) {
                Tab(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.People, "Cuentas", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cuentas (${users.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LiveTv, "Directos", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Transmisiones (${activeStreams.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Tab contents
            Crossfade(targetState = currentTab, label = "tab_transition") { tab ->
                when (tab) {
                    0 -> {
                        // Accounts List Tab
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            // Search bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Buscar usuario por @Nombre...", color = Color.Gray) },
                                leadingIcon = { Icon(Icons.Default.Search, "Buscar", tint = Color.LightGray) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = tikTokPink
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_search_input")
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            if (filteredUsers.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No se encontraron usuarios.", color = Color.Gray)
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(items = filteredUsers, key = { it.username }) { account ->
                                        AccountAdminCard(
                                            account = account,
                                            viewModel = viewModel,
                                            isSelf = account.username == currentUser?.username
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Active Transmissions Tab
                        if (activeStreams.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.TvOff, "vacio", tint = Color.Gray, modifier = Modifier.size(48.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No hay transmisiones activas para moderar.", color = Color.Gray)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(items = activeStreams, key = { it.id }) { stream ->
                                    ActiveStreamAdminCard(
                                        stream = stream,
                                        onTerminate = { viewModel.terminateLive(stream.id) }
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

@Composable
fun AccountAdminCard(
    account: UserAccount,
    viewModel: LiveViewModel,
    isSelf: Boolean
) {
    var showUnbanPicker by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Username and custom tags
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${account.username}",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                        if (account.isVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verificado",
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Multi badge row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        // Moderator status pill
                        if (account.isModerator) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF00E676).copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("MODERADOR", color = Color(0xFF00E676), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Ban status
                        if (account.isCurrentlyBanned()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFFF2D55).copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("SUSPENDIDO", color = Color(0xFFFF2D55), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Gray.copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("Activo", color = Color.White, fontSize = 9.sp)
                            }
                        }
                    }
                }

                // If currently banned, show information + unban button
                if (account.isCurrentlyBanned()) {
                    Button(
                        onClick = { viewModel.unbanUserAccount(account.username) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Permitir Acceso", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Expose Ban Details if banned
            if (account.isBanned) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E171B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Motivo: ${account.banReason ?: "No especificada"}", color = Color(0xFFFFB4AB), fontSize = 11.sp)
                        Text("Expira: ${account.getBanStatusMessage()}", color = Color(0xFFFFCC00), fontSize = 11.sp)
                    }
                }
            }

            Divider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 12.dp))

            // Action row buttons: Verify, Promote status, Ban config, Delete account
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Toggle Verification icon button
                OutlinedButton(
                    onClick = { viewModel.toggleVerification(account.username) },
                    enabled = !isSelf, // Prevent overriding self verified badge
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2196F3)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                ) {
                    Icon(
                        imageVector = if (account.isVerified) Icons.Default.VerifiedUser else Icons.Default.Verified,
                        contentDescription = "Verificar",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(if (account.isVerified) "Quitar Check" else "Verificar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                // Toggle Moderator icon button
                OutlinedButton(
                    onClick = { viewModel.toggleModerator(account.username) },
                    enabled = !isSelf && !account.username.equals("MANUEL_MODS_GAMES", ignoreCase = true), // Can't demote superadmin
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF00E676)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Promover",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(if (account.isModerator) "Quitar Mod" else "Hacer Mod", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                // Delete Account
                IconButton(
                    onClick = { viewModel.deleteUserAccount(account.username) },
                    enabled = !isSelf && !account.username.equals("MANUEL_MODS_GAMES", ignoreCase = true), // Can't ban or delete superadmin
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFF333333), contentColor = Color(0xFFFF2D55)),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar cuenta",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveStreamAdminCard(
    stream: LiveStream,
    onTerminate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stream.title,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 1
                )
                Text(
                    text = "Emitido por: @${stream.hostUsername}",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = "${stream.viewerCount} espectadores • ${stream.likeCount} me gusta",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Button(
                onClick = onTerminate,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2D55)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Stop, "Detener", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Cerrar Live", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
