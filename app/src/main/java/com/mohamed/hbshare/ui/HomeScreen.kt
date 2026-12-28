package com.mohamed.hbshare.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamed.hbshare.RoomViewModel
import com.mohamed.hbshare.UiState

@Composable
fun HomeScreen(state: UiState, vm: RoomViewModel) {
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(HbPurpleDeep, HbPurple))),
                contentAlignment = Alignment.Center,
            ) {
                Text("H", color = HbBg, fontWeight = FontWeight.Black, fontSize = 22.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("هيبر شير", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "متصفح مشترك لكل اللي في الغرفة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = HbMuted)
            }
        }

        Spacer(Modifier.height(28.dp))

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("اسمك في الغرفة", style = MaterialTheme.typography.labelLarge, color = HbMuted)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.name,
                    onValueChange = vm::setName,
                    singleLine = true,
                    placeholder = { Text("مثال: محمد") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { vm.createRoom() },
            enabled = !state.busy,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = HbPurpleDeep, contentColor = HbText),
        ) {
            if (state.busy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = HbText)
            } else {
                Text("أنشئ غرفة جديدة", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(24.dp))

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("عندك كود؟", style = MaterialTheme.typography.labelLarge, color = HbMuted)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.codeInput,
                        onValueChange = vm::setCodeInput,
                        singleLine = true,
                        placeholder = { Text("ABC123") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { vm.joinByCode() },
                        enabled = !state.busy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HbSurface2, contentColor = HbText),
                    ) { Text("انضم") }
                }

                Spacer(Modifier.height(18.dp))
                Text("أو الصق لينك الغرفة", style = MaterialTheme.typography.labelLarge, color = HbMuted)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.linkInput,
                    onValueChange = vm::setLinkInput,
                    singleLine = true,
                    placeholder = { Text("hbshare://ABC123/xyz12345") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { vm.joinByLink() },
                    enabled = !state.busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("انضم باللينك") }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "مفيش كلمة سر ولا حساب. الكود أو اللينك هو كل حاجة محتاجها.\n" +
                "الغرفة بتقفل لوحدها بعد ١٥ دقيقة من خروج آخر واحد، عشان الدقائق المجانية متتصرفش على الفاضي.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(40.dp))
    }

    if (showSettings) {
        SettingsDialog(state, vm) { showSettings = false }
    }
}

@Composable
private fun SettingsDialog(state: UiState, vm: RoomViewModel, onClose: () -> Unit) {
    var worker by remember { mutableStateOf(state.workerBase) }
    var key by remember { mutableStateOf(state.apiKey) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("الإعدادات") },
        text = {
            Column {
                Text("لينك سيرفر الغرف (Worker)", style = MaterialTheme.typography.labelLarge, color = HbMuted)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = worker,
                    onValueChange = { worker = it },
                    singleLine = true,
                    placeholder = { Text("https://xxxx.workers.dev") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text("مفتاح هايبربيم (اختياري — للاختبار بس)", style = MaterialTheme.typography.labelLarge, color = HbMuted)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "لو سبت لينك السيرفر فاضي، التطبيق هيحاول يكلم هايبربيم مباشرة بالمفتاح اللي فوق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.setWorkerBase(worker)
                vm.setApiKey(key)
                onClose()
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } },
    )
}
