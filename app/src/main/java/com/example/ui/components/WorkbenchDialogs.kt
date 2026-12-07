package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LabVerificationResult
import com.example.data.TrainingLab
import com.example.model.CircuitCategory
import com.example.model.ComponentCategory
import com.example.model.ComponentType
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.FaultRed
import com.example.ui.theme.LiveGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentPaletteSheet(
  onDismiss: () -> Unit,
  onSelectComponent: (ComponentType) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf<ComponentCategory?>(null) }
  val filtered = remember(selectedCategory) {
    if (selectedCategory == null) ComponentType.entries
    else ComponentType.entries.filter { it.category == selectedCategory }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 24.dp),
    ) {
      Text(
        text = "Tambah Komponen Listrik",
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(horizontal = 20.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("Semua") },
          )
        }
        items(ComponentCategory.entries) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat.labelId) },
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.height(360.dp),
      ) {
        items(filtered, key = { it.name }) { type ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 2.dp,
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onSelectComponent(type)
                onDismiss()
              }
              .testTag("palette_item_${type.name}"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = type.title,
                  style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = type.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Icon(
                imageVector = Icons.Filled.AddCircleOutline,
                contentDescription = "Tambah ${type.title}",
                tint = CopperAmber,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SaveCircuitDialog(
  initialTitle: String,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onConfirmSave: (String, String, CircuitCategory) -> Unit,
) {
  var title by remember(initialTitle) { mutableStateOf(initialTitle) }
  var description by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(CircuitCategory.SANDBOX) }

  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    title = { Text("Simpan Rangkaian ke Cloud") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= 60) title = it },
          label = { Text("Nama Proyek") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("save_title_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { if (it.length <= 200) description = it },
          label = { Text("Catatan (Opsional)") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Kategori", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          CircuitCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.label, style = MaterialTheme.typography.bodySmall) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmSave(title, description, category) },
        enabled = title.trim().isNotEmpty() && !isSaving,
        modifier = Modifier.testTag("confirm_save_button"),
      ) {
        Text(if (isSaving) "Menyimpan..." else "Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) {
        Text("Batal")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabGuideSheet(
  lab: TrainingLab,
  onDismiss: () -> Unit,
  onLoadSolution: () -> Unit,
  onVerify: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Panduan Lab ${lab.number}: ${lab.title}",
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = lab.objective,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("Langkah Pengkabelan:", style = MaterialTheme.typography.titleSmall)
          lab.wiringSteps.forEachIndexed { i, step ->
            Text(
              text = "${i + 1}. $step",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            onLoadSolution()
            onDismiss()
          },
          modifier = Modifier.weight(1f),
        ) {
          Text("Lihat Solusi")
        }
        Button(
          onClick = {
            onDismiss()
            onVerify()
          },
          modifier = Modifier.weight(1f),
        ) {
          Text("Uji Rangkaian")
        }
      }
    }
  }
}

@Composable
fun LabVerificationDialog(
  result: LabVerificationResult,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = if (result.passed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
        contentDescription = null,
        tint = if (result.passed) LiveGreen else FaultRed,
        modifier = Modifier.size(36.dp),
      )
    },
    title = {
      Text(if (result.passed) "Uji Rangkaian Berhasil! (${result.score} Poin)" else "Rangkaian Belum Tepat")
    },
    text = {
      Text(
        text = result.feedback,
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(onClick = onDismiss) {
        Text("Tutup")
      }
    },
  )
}
