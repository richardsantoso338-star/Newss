package id.hpdealfinder.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import id.hpdealfinder.ui.OperationUiState
import id.hpdealfinder.ui.glasmio.GlasmioGroupedSection
import id.hpdealfinder.ui.glasmio.GlasmioSwitchRow
import id.hpdealfinder.ui.glasmio.GlasmioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddManualSheet(
    initialText: String,
    manualState: OperationUiState,
    onDismiss: () -> Unit,
    onSubmit: (rawTextOrUrl: String, autoSave: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glassColors = GlasmioTheme.colors
    var inputText by remember(initialText) { mutableStateOf(initialText) }
    var autoSave by remember { mutableStateOf(true) }

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassColors.groupedBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Analisis Postingan / Link Threads",
                style = MaterialTheme.typography.titleLarge,
                color = glassColors.content
            )
            Text(
                text = "Tempel teks postingan Threads (bahasa santai/gaul) atau tautan Threads publik (threads.net). Model lokal Transformers.js akan mendeteksi konteks promo, skor relevansi, lokasi mall, dan status aktifnya.",
                style = MaterialTheme.typography.bodySmall,
                color = glassColors.secondaryContent
            )

            GlasmioGroupedSection {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("Teks atau tautan Threads publik") },
                    placeholder = { Text("Contoh: https://www.threads.net/@akun/post/... atau teks postingan promo mall") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .testTag("manual_input_text")
                )
            }

            GlasmioGroupedSection {
                GlasmioSwitchRow(
                    title = "Simpan otomatis ke Tersimpan",
                    subtitle = "Bertahan selama 14 hari sebelum terhapus otomatis",
                    checked = autoSave,
                    onCheckedChange = { autoSave = it },
                    switchTag = "checkbox_autosave"
                )
            }

            if (manualState is OperationUiState.Error) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = manualState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            val isLoading = manualState is OperationUiState.Loading
            Button(
                onClick = { onSubmit(inputText, autoSave) },
                enabled = !isLoading && inputText.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_manual_ai")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text((manualState as OperationUiState.Loading).stepMessage)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Analisis dengan Transformers.js")
                }
            }
        }
    }
}
