package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SavedLabProgressDoc
import com.example.data.TrainingLab
import com.example.data.TrainingLabs
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateDeep
import com.example.viewmodel.UiState

@Composable
fun LabsScreen(
  progressState: UiState<Map<String, SavedLabProgressDoc>>,
  onStartChallenge: (TrainingLab) -> Unit,
  onOpenSolution: (TrainingLab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val progressMap = (progressState as? UiState.Success)?.data ?: emptyMap()
  val completedCount = TrainingLabs.allLabs.count { progressMap[it.id]?.completed == true }
  val totalCount = TrainingLabs.allLabs.size

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Surface(
          color = SlateCard,
          shape = MaterialTheme.shapes.large,
          tonalElevation = 3.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Modul Praktikum Kabel",
              style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Pelajari instalasi listrik rumah tangga hingga panel kontrol industri secara bertahap.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Progres Kelulusan",
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text = "$completedCount / $totalCount Lab Selesai",
                style = MaterialTheme.typography.labelMedium,
                color = LiveGreen,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { if (totalCount > 0) completedCount.toFloat() / totalCount else 0f },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
              color = LiveGreen,
            )
          }
        }
      }

      items(TrainingLabs.allLabs, key = { it.id }) { lab ->
        val prog = progressMap[lab.id]
        val isCompleted = prog?.completed == true

        Surface(
          color = SlateCard,
          shape = MaterialTheme.shapes.large,
          tonalElevation = 2.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("lab_card_${lab.id}"),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  color = CopperAmber.copy(alpha = 0.18f),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = "LAB ${lab.number}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CopperAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
                Surface(
                  color = ElectricCyan.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = lab.difficulty,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }

              if (isCompleted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Lulus",
                    tint = LiveGreen,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "${prog.score} pts",
                    style = MaterialTheme.typography.labelMedium,
                    color = LiveGreen,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = lab.title,
              style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = lab.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { onOpenSolution(lab) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("lab_solution_${lab.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Visibility,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Contoh Jadi")
              }
              Button(
                onClick = { onStartChallenge(lab) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("lab_start_${lab.id}"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = CopperAmber,
                  contentColor = SlateDeep,
                ),
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rakit Sendiri", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}
