package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConnectionStatus
import com.example.data.PersianFormat
import com.example.ui.MarstanUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnlineLobbyScreen(
    state: MarstanUiState,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onQuickMatch: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val lobby = state.onlineLobby
    var serverUrl by remember(state.settings.serverUrl) { mutableStateOf(state.settings.serverUrl) }
    var roomCode by remember { mutableStateOf("") }

    val isConnected = lobby.status == ConnectionStatus.CONNECTED
    val statusColor = when (lobby.status) {
        ConnectionStatus.CONNECTED -> NeonEmerald
        ConnectionStatus.CONNECTING, ConnectionStatus.RECONNECTING -> RoyalGold
        ConnectionStatus.ERROR -> DangerCrimson
        ConnectionStatus.DISCONNECTED -> TextSecondary
    }
    val statusText = when (lobby.status) {
        ConnectionStatus.CONNECTED -> stringResource(R.string.online_status_connected)
        ConnectionStatus.CONNECTING -> stringResource(R.string.online_status_connecting)
        ConnectionStatus.RECONNECTING -> stringResource(R.string.online_status_reconnecting)
        ConnectionStatus.ERROR -> stringResource(R.string.online_status_error)
        ConnectionStatus.DISCONNECTED -> stringResource(R.string.online_status_disconnected)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MarstanTopBar(title = stringResource(R.string.online_title), onBack = onBack)

            // Live connection indicator pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ArenaSurface)
                    .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Spacer(modifier = Modifier.width(6.dp))
                Text(statusText, style = MaterialTheme.typography.labelMedium, color = statusColor)
                if (isConnected && lobby.pingMs > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${PersianFormat.rawNumber(lobby.pingMs)} ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pane 1: Server connection & honest zero-bot info
            GlassCard(
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = statusColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.online_server_url), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        modifier = Modifier.fillMaxWidth().testTag("online_server_url_input"),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.online_server_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary.copy(alpha = 0.7f)
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = NeonCyan) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = ArenaBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = NeonCyan,
                            focusedContainerColor = ArenaDeep.copy(alpha = 0.6f),
                            unfocusedContainerColor = ArenaDeep.copy(alpha = 0.5f)
                        )
                    )

                    if (lobby.errorMessage.isNotEmpty()) {
                        Text(
                            text = lobby.errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerCrimson
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onConnect(serverUrl) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("online_connect_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ArenaDeep)
                        ) {
                            Text(stringResource(R.string.online_connect), style = MaterialTheme.typography.labelLarge)
                        }
                        if (isConnected) {
                            OutlinedButton(
                                onClick = onDisconnect,
                                modifier = Modifier.height(48.dp).testTag("online_disconnect_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(stringResource(R.string.online_disconnect), color = DangerCrimson)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.online_no_bots_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonEmerald.copy(alpha = 0.92f)
                    )
                    Text(
                        text = stringResource(R.string.online_deploy_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Pane 2: Matchmaking & Room Creation/Joining
            GlassCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                borderColor = if (isConnected) NeonEmerald.copy(alpha = 0.5f) else ArenaBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onQuickMatch,
                        enabled = isConnected,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("online_quick_match_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ArenaDeep)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.online_quick_match),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }

                    OutlinedButton(
                        onClick = onCreateRoom,
                        enabled = isConnected,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("online_create_room_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.online_create_room), color = RoyalGold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = roomCode,
                            onValueChange = { roomCode = it.uppercase().take(8) },
                            enabled = isConnected,
                            modifier = Modifier.weight(1f).testTag("online_room_code_input"),
                            singleLine = true,
                            label = { Text(stringResource(R.string.online_room_code)) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonEmerald,
                                unfocusedBorderColor = ArenaBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        Button(
                            onClick = { onJoinRoom(roomCode) },
                            enabled = isConnected && roomCode.isNotBlank(),
                            modifier = Modifier.height(52.dp).testTag("online_join_room_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ArenaDeep)
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.online_join_room), style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (lobby.roomCode.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ArenaDeep.copy(alpha = 0.65f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Group, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${stringResource(R.string.online_players_count)}: ${PersianFormat.rawNumber(lobby.playersCount)}", color = TextPrimary)
                            }
                            Text(lobby.roomCode, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                        }
                    } else if (isConnected) {
                        Text(
                            text = stringResource(R.string.online_waiting_players),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
