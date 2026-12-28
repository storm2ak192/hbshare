package com.mohamed.hbshare.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.mohamed.hbshare.RoomViewModel
import com.mohamed.hbshare.UiState
import com.mohamed.hbshare.web.PlayerWeb

@Composable
fun RoomScreen(state: UiState, vm: RoomViewModel) {
    var fullscreen by remember { mutableStateOf(false) }
    var sideChat by remember { mutableStateOf(true) }
    var bottomChat by remember { mutableStateOf(true) }

    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(fullscreen) {
        val window = (context as? Activity)?.window
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, !fullscreen)
            val controller = WindowCompat.getInsetsController(window, view)
            if (fullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    BackHandler(enabled = fullscreen) { fullscreen = false }
    BackHandler(enabled = !fullscreen) { vm.leaveRoom(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (!fullscreen) {
            TopBar(state, vm, onFullscreen = { fullscreen = true })
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val panelWidth = 300.dp
            val handleWidth = if (fullscreen) 20.dp else 0.dp
            val sideSpace = if (fullscreen && sideChat) panelWidth + handleWidth else handleWidth
            val bottomSpace = if (!fullscreen && bottomChat) 190.dp else 0.dp

            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(end = sideSpace, bottom = bottomSpace),
                ) {
                    PlayerWeb(
                        embedUrl = state.session?.embedUrl.orEmpty(),
                        adminToken = state.session?.adminToken.orEmpty(),
                        modifier = Modifier.fillMaxSize(),
                        onReady = { vm.onPlayerReady(it) },
                        onFallback = { vm.onSimpleMode() },
                    )

                    if (state.simpleMode) {
                        Text(
                            "وضع بسيط: الكل يقدر يتحكم في نفس الوقت",
                            fontSize = 10.sp,
                            color = HbMuted,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .background(HbSurface.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    ControlPill(
                        controllerName = state.controllerName,
                        onClick = { vm.takeControl() },
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )

                    if (fullscreen) {
                        IconButton(
                            onClick = { fullscreen = false },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .background(HbSurface.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
                        ) {
                            Icon(Icons.Rounded.FullscreenExit, contentDescription = "خروج من ملء الشاشة", tint = HbText)
                        }
                    }
                }

                if (!fullscreen && bottomChat) {
                    ChatPanel(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomSpace),
                        messages = state.chat,
                        participants = state.participants,
                        status = state.chatStatus,
                        onSend = { vm.send(it) },
                    )
                }

                if (!fullscreen && !bottomChat) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(HbSurface)
                            .clickable { bottomChat = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, tint = HbPurple, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("الشات", fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text("افتح", fontSize = 12.sp, color = HbMuted)
                    }
                }

                if (fullscreen) {
                    Row(Modifier.align(Alignment.CenterEnd).fillMaxHeight()) {
                        Box(
                            modifier = Modifier
                                .width(handleWidth)
                                .fillMaxHeight()
                                .background(HbSurface)
                                .clickable { sideChat = !sideChat },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (sideChat) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                                contentDescription = "الشات",
                                tint = HbPurple,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (sideChat) {
                            ChatPanel(
                                modifier = Modifier.width(panelWidth).fillMaxHeight(),
                                messages = state.chat,
                                participants = state.participants,
                                status = state.chatStatus,
                                onSend = { vm.send(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlPill(controllerName: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = HbSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("✋", fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                if (controllerName.isNullOrBlank()) "خد التحكم" else "التحكم مع $controllerName",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun TopBar(state: UiState, vm: RoomViewModel, onFullscreen: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HbSurface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(HbSurface2)
                .clickable {
                    clipboard.setText(AnnotatedString(state.shareLink))
                    toast(context, "تم نسخ لينك الغرفة")
                }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                state.roomCode,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 2.sp,
            )
        }

        Spacer(Modifier.width(4.dp))

        IconButton(onClick = { share(context, state.shareLink) }) {
            Icon(Icons.Rounded.Share, contentDescription = "شارك اللينك", tint = HbMuted)
        }

        Spacer(Modifier.weight(1f))

        Text(
            "${state.participants.size} في الغرفة",
            fontSize = 11.sp,
            color = HbMuted,
        )

        IconButton(onClick = onFullscreen) {
            Icon(Icons.Rounded.Fullscreen, contentDescription = "ملء الشاشة", tint = HbMuted)
        }

        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "المزيد", tint = HbMuted)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("خروج من الغرفة") },
                    onClick = {
                        menuOpen = false
                        vm.leaveRoom(false)
                    },
                )
                DropdownMenuItem(
                    text = { Text("سيب التحكم للكل") },
                    onClick = {
                        menuOpen = false
                        vm.giveEveryoneControl()
                    },
                )
                DropdownMenuItem(
                    text = { Text("اقفل الغرفة للكل") },
                    onClick = {
                        menuOpen = false
                        vm.leaveRoom(true)
                    },
                )
            }
        }
    }
}

private fun share(context: Context, link: String) {
    if (link.isBlank()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, link)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "ابعت لينك الغرفة")) }
}

private fun toast(context: Context, message: String) {
    runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
}
