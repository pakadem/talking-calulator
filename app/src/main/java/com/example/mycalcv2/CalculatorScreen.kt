package com.example.mycalcv2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CalculatorScreen(viewModel: CalculatorViewModel, onMicClick: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        // Live Expression Display
        Text(
            text = uiState.expression,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            fontSize = 24.sp,
            color = Color.Gray,
            textAlign = TextAlign.End,
            maxLines = 2
        )

        // Main Result Display
        Text(
            text = uiState.result,
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            fontSize = 64.sp,
            color = if (uiState.error != null) Color.Red else Color.White,
            textAlign = TextAlign.End,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )

        if (uiState.isVoiceActive) {
            Text(
                text = "Listening...",
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                color = Color.Green,
                textAlign = TextAlign.Center
            )
        }

        val buttons = listOf(
            listOf("C", "±", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "DEL", "=")
        )

        buttons.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { label ->
                    CalculatorButton(
                        label = label,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.onButtonClick(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Microphone Button
        FloatingActionButton(
            onClick = onMicClick,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp),
            containerColor = if (uiState.isVoiceActive) Color.Red else MaterialTheme.colorScheme.primary,
            shape = CircleShape
        ) {
            Icon(Icons.Default.Mic, contentDescription = "Voice Input", tint = Color.White)
        }
    }
}

@Composable
fun CalculatorButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    val containerColor = when {
        label == "=" -> Color(0xFFFF9800)
        listOf("÷", "×", "-", "+").contains(label) -> Color(0xFF4CAF50)
        listOf("C", "±", "%", "DEL").contains(label) -> Color.DarkGray
        else -> Color(0xFF333333)
    }

    Button(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text = label, fontSize = 24.sp, color = Color.White)
    }
}
