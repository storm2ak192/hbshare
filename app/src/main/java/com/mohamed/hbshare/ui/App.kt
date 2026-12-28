package com.mohamed.hbshare.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.mohamed.hbshare.RoomViewModel
import com.mohamed.hbshare.Screen

@Composable
fun AppRoot(vm: RoomViewModel, incomingCode: String?) {
    val state by vm.state.collectAsState()

    LaunchedEffect(incomingCode) {
        if (!incomingCode.isNullOrBlank()) vm.prefillCode(incomingCode)
    }

    when (state.screen) {
        Screen.Home -> HomeScreen(state, vm)
        Screen.Room -> RoomScreen(state, vm)
    }

    val err = state.error
    if (err != null) {
        AlertDialog(
            onDismissRequest = { vm.clearError() },
            confirmButton = {
                TextButton(onClick = { vm.clearError() }) { Text("تمام") }
            },
            title = { Text("مشكلة") },
            text = { Text(err) },
        )
    }
}
