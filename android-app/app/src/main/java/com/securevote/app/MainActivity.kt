package com.securevote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.securevote.app.ui.DebugUiState
import com.securevote.app.ui.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                SecureVoteDebugScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecureVoteDebugScreen(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SecureVote — GĐ1 Foundation Debug") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Chỉ dùng kiểm thử truyền dữ liệu (GĐ1). Không phải xác thực bảo mật thật.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = state.bridgeUrl,
                onValueChange = viewModel::updateBridgeUrl,
                label = { Text("Card Bridge Base URL") },
                singleLine = true,
                enabled = !state.useMockTransport && !state.isRunning,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.backendUrl,
                onValueChange = viewModel::updateBackendUrl,
                label = { Text("Backend FastAPI Base URL") },
                singleLine = true,
                enabled = !state.isRunning,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.cardRef,
                onValueChange = viewModel::updateCardRef,
                label = { Text("Card Ref") },
                singleLine = true,
                enabled = !state.isRunning,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.useMockTransport) {
                            "Chế độ: MOCK LOCAL (Không qua Simulator)"
                        } else {
                            "Chế độ: SimulatorTransport (Card Bridge)"
                        },
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.useMockTransport) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    Text(
                        text = "Mock chỉ dùng phát triển độc lập, không tính là demo tích hợp.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = state.useMockTransport,
                    onCheckedChange = viewModel::setUseMockTransport,
                    enabled = !state.isRunning
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::checkServicesHealth,
                    enabled = !state.isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Check /health")
                }
                Button(
                    onClick = viewModel::runTransportFlow,
                    enabled = !state.isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.isRunning) "Đang chạy..." else "Chạy luồng GĐ1")
                }
            }

            OutlinedButton(
                onClick = viewModel::fetchSampleElections,
                enabled = !state.isRunning,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tải Elections mẫu (tùy chọn)")
            }

            HealthCard(state)

            state.errorMessage?.let { error ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "LỖI LUỒNG TRUYỀN DỮ LIỆU",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            state.lastResult?.let { res ->
                val containerColor = if (res.isMock) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (res.isMock) {
                                "${res.backendStatus} [MOCK LOCAL]"
                            } else {
                                res.backendStatus
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Version: ${res.appletVersion} (hex: ${res.versionHex})")
                        Text("Demo Card ID: ${res.cardIdHex}")
                        Text("Backend Session: ${res.backendSessionId}", fontFamily = FontFamily.Monospace)
                        Text("Challenge: ${res.challengeHex}", fontFamily = FontFamily.Monospace)
                        Text("Echo: ${res.echoHex}", fontFamily = FontFamily.Monospace)
                        Text("SW: ${res.echoSw}")
                    }
                }
            }

            if (state.electionsNote != null || state.sampleElections.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Elections mẫu (DEV)", fontWeight = FontWeight.SemiBold)
                        state.electionsNote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        state.sampleElections.forEach { election ->
                            Text("• ${election.title} (${election.id})")
                            election.candidates.forEach { c ->
                                Text("   - ${c.name}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (state.logs.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Nhật ký thực thi", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.logs.joinToString("\n"),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthCard(state: DebugUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Trạng thái dịch vụ", fontWeight = FontWeight.SemiBold)
            Text("Bridge: ${state.bridgeHealth}", style = MaterialTheme.typography.bodySmall)
            Text("Backend: ${state.backendHealth}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
