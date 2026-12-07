package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PotentialType
import com.example.model.WireColorType
import com.example.model.WorkbenchTool
import com.example.ui.components.CircuitCanvas
import com.example.ui.components.ComponentPaletteSheet
import com.example.ui.components.LabGuideSheet
import com.example.ui.components.LabVerificationDialog
import com.example.ui.components.SaveCircuitDialog
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FaultRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateDeep
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlatePanel
import com.example.viewmodel.SimuKabelViewModel
import com.example.viewmodel.WorkbenchUiState

@Composable
fun WorkbenchScreen(
  uiState: WorkbenchUiState,
  viewModel: SimuKabelViewModel,
  modifier: Modifier = Modifier,
) {
  var showPalette by remember { mutableStateOf(false) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var showLabGuide by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    // Top Telemetry & Action Bar
    Surface(
      color = SlatePanel,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = uiState.activeCircuitTitle,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${uiState.components.size} komponen • ${uiState.wires.size} kabel • ${uiState.diagnostics.totalPowerWatts}W (${uiState.diagnostics.totalCurrentAmps}A)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (uiState.activeLab != null) {
              FilledTonalIconButton(
                onClick = { showLabGuide = true },
                modifier = Modifier.testTag("lab_guide_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.MenuBook,
                  contentDescription = "Panduan Lab",
                  tint = ElectricCyan,
                )
              }
            }

            FilledTonalIconButton(
              onClick = { showSaveDialog = true },
              modifier = Modifier.testTag("save_circuit_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = "Simpan Rangkaian",
                tint = CopperAmber,
              )
            }

            // Simulation Power Toggle
            Surface(
              color = if (uiState.simulationEnabled) LiveGreen.copy(alpha = 0.2f) else SlateCard,
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .border(
                  1.dp,
                  if (uiState.simulationEnabled) LiveGreen else MaterialTheme.colorScheme.outline,
                  RoundedCornerShape(50),
                )
                .clickable { viewModel.toggleSimulation() }
                .testTag("simulation_toggle_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.PowerSettingsNew,
                  contentDescription = "Saklar Simulasi",
                  tint = if (uiState.simulationEnabled) LiveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (uiState.simulationEnabled) "LIVE" else "MATI",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (uiState.simulationEnabled) LiveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        // Active Lab quick action strip
        if (uiState.activeLab != null) {
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Target: ${uiState.activeLab.objective}",
              style = MaterialTheme.typography.bodySmall,
              color = ElectricCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { viewModel.verifyActiveLab() },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier
                .height(34.dp)
                .testTag("verify_lab_button"),
              colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = SlateDeep,
              ),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Uji", style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        // Short-Circuit Alert Banner
        AnimatedVisibility(visible = uiState.diagnostics.shortCircuitDetected) {
          Surface(
            color = FaultRed.copy(alpha = 0.2f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp)
              .border(1.dp, FaultRed, MaterialTheme.shapes.small),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Peringatan Korsleting",
                tint = FaultRed,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = uiState.diagnostics.shortCircuitMessage,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFECACA),
              )
            }
          }
        }
      }
    }

    // Main Interactive Canvas
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      CircuitCanvas(
        components = uiState.components,
        wires = uiState.wires,
        diagnostics = uiState.diagnostics,
        simulationEnabled = uiState.simulationEnabled,
        activeTool = uiState.activeTool,
        pendingTerminal = uiState.pendingTerminal,
        onMoveComponent = viewModel::moveComponent,
        onTapComponent = viewModel::onComponentTap,
        onTapTerminal = viewModel::onTerminalTap,
        onTapWire = viewModel::onWireTap,
      )

      // Pending Wire Instruction Pill
      if (uiState.pendingTerminal != null) {
        Surface(
          color = ElectricCyan,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 10.dp),
        ) {
          Text(
            text = "Ketuk terminal tujuan untuk menyambung kabel (${uiState.selectedWireColor.code})",
            style = MaterialTheme.typography.labelMedium,
            color = SlateDeep,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
        }
      }

      // Tespen / Multimeter Floating Readout Card
      val reading = uiState.probedReading
      if (reading != null && uiState.activeTool == WorkbenchTool.TEST_PEN) {
        Surface(
          color = SlateElevated.copy(alpha = 0.96f),
          shape = MaterialTheme.shapes.medium,
          tonalElevation = 6.dp,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(12.dp)
            .border(
              1.5.dp,
              if (reading.isLive) CopperAmber else ElectricCyan,
              MaterialTheme.shapes.medium,
            ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = when {
                reading.potential == PotentialType.SHORT -> FaultRed
                reading.isLive -> CopperAmber
                else -> ElectricCyan
              },
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Tespen Terminal ${reading.terminalId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = reading.potential.displayLabel,
                style = MaterialTheme.typography.titleSmall,
                color = if (reading.isLive) CopperAmber else MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            TextButton(onClick = { viewModel.dismissTestPen() }) {
              Text("Tutup")
            }
          }
        }
      }
    }

    // Bottom Tool & Cable Color Dock
    Surface(
      color = SlatePanel,
      tonalElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Cable Color Selector strip (shown when Wire tool is active)
        AnimatedVisibility(visible = uiState.activeTool == WorkbenchTool.WIRE) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Kabel:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WireColorType.entries.forEach { wireColor ->
              val selected = uiState.selectedWireColor == wireColor
              Surface(
                color = if (selected) wireColor.color.copy(alpha = 0.25f) else SlateCard,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) wireColor.color else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(50),
                  )
                  .clickable { viewModel.setWireColor(wireColor) },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(wireColor.color),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = wireColor.code,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        // Primary Workbench Tools Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ToolChipButton(
              icon = Icons.Filled.OpenWith,
              label = "Geser",
              selected = uiState.activeTool == WorkbenchTool.MOVE_INTERACT,
              onClick = { viewModel.setTool(WorkbenchTool.MOVE_INTERACT) },
              testTag = "tool_move",
            )
            ToolChipButton(
              icon = Icons.Filled.Cable,
              label = "Kabel",
              selected = uiState.activeTool == WorkbenchTool.WIRE,
              onClick = { viewModel.setTool(WorkbenchTool.WIRE) },
              testTag = "tool_wire",
            )
            ToolChipButton(
              icon = Icons.Filled.ElectricMeter,
              label = "Tespen",
              selected = uiState.activeTool == WorkbenchTool.TEST_PEN,
              onClick = { viewModel.setTool(WorkbenchTool.TEST_PEN) },
              testTag = "tool_tespen",
            )
            ToolChipButton(
              icon = Icons.Filled.Delete,
              label = "Hapus",
              selected = uiState.activeTool == WorkbenchTool.DELETE,
              selectedColor = FaultRed,
              onClick = { viewModel.setTool(WorkbenchTool.DELETE) },
              testTag = "tool_delete",
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { viewModel.undo() },
              enabled = uiState.canUndo,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Undo",
              )
            }
            FilledTonalIconButton(
              onClick = { showPalette = true },
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = CopperAmber,
                contentColor = SlateDeep,
              ),
              modifier = Modifier.testTag("add_component_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Tambah Komponen",
              )
            }
          }
        }
      }
    }
  }

  if (showPalette) {
    ComponentPaletteSheet(
      onDismiss = { showPalette = false },
      onSelectComponent = { type -> viewModel.addComponent(type) },
    )
  }

  if (showSaveDialog) {
    SaveCircuitDialog(
      initialTitle = uiState.activeCircuitTitle,
      isSaving = uiState.isSaving,
      onDismiss = { showSaveDialog = false },
      onConfirmSave = { title, desc, cat ->
        viewModel.saveCurrentCircuit(title, desc, cat)
        showSaveDialog = false
      },
    )
  }

  if (showLabGuide && uiState.activeLab != null) {
    LabGuideSheet(
      lab = uiState.activeLab,
      onDismiss = { showLabGuide = false },
      onLoadSolution = { viewModel.loadLab(uiState.activeLab, withSolution = true) },
      onVerify = { viewModel.verifyActiveLab() },
    )
  }

  val verification = uiState.lastVerification
  if (verification != null) {
    LabVerificationDialog(
      result = verification,
      onDismiss = { viewModel.dismissVerification() },
    )
  }
}

@Composable
private fun ToolChipButton(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  selectedColor: Color = CopperAmber,
) {
  Surface(
    color = if (selected) selectedColor.copy(alpha = 0.2f) else SlateCard,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(12.dp))
      .border(
        width = 1.dp,
        color = if (selected) selectedColor else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
      )
      .clickable { onClick() }
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
