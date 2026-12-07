package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.CircuitComponent
import com.example.model.ComponentType
import com.example.model.MotorDirection
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.CopperAmberLight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FaultRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlatePanel

@Composable
fun ComponentSymbolGraphic(
  component: CircuitComponent,
  simulationEnabled: Boolean,
  motorAngle: Float,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val activeLive = simulationEnabled && component.energized

    when (component.type) {
      ComponentType.POWER_1P, ComponentType.POWER_3P, ComponentType.DC_PSU -> {
        val color = if (component.active && simulationEnabled) CopperAmber else SlateBorder
        drawRoundRect(
          color = color.copy(alpha = 0.22f),
          topLeft = Offset(cx - 24f, cy - 12f),
          size = Size(48f, 24f),
          cornerRadius = CornerRadius(6f, 6f),
        )
        // Lightning bolt / sine wave line
        drawLine(color, Offset(cx - 14f, cy), Offset(cx - 4f, cy - 8f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color, Offset(cx - 4f, cy - 8f), Offset(cx + 4f, cy + 8f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color, Offset(cx + 4f, cy + 8f), Offset(cx + 14f, cy), strokeWidth = 3f, cap = StrokeCap.Round)
      }

      ComponentType.MCB_1P, ComponentType.MCB_3P -> {
        // Breaker slot + toggle lever
        val w = if (component.type == ComponentType.MCB_3P) 56f else 28f
        drawRoundRect(
          color = SlatePanel,
          topLeft = Offset(cx - w / 2f, cy - 16f),
          size = Size(w, 32f),
          cornerRadius = CornerRadius(6f, 6f),
        )
        val leverColor = when {
          component.tripped -> FaultRed
          component.active -> LiveGreen
          else -> SlateBorder
        }
        val leverY = if (component.active && !component.tripped) cy - 10f else cy + 2f
        drawRoundRect(
          color = leverColor,
          topLeft = Offset(cx - (w / 2f - 4f), leverY),
          size = Size(w - 8f, 10f),
          cornerRadius = CornerRadius(4f, 4f),
        )
      }

      ComponentType.SWITCH_SINGLE -> {
        val color = if (component.active) CopperAmber else SlateBorder
        drawCircle(color, radius = 4f, center = Offset(cx - 16f, cy))
        drawCircle(color, radius = 4f, center = Offset(cx + 16f, cy))
        val endY = if (component.active) cy else cy - 14f
        drawLine(
          color = color,
          start = Offset(cx - 16f, cy),
          end = Offset(cx + 14f, endY),
          strokeWidth = 3.5f,
          cap = StrokeCap.Round,
        )
      }

      ComponentType.SWITCH_TUKAR -> {
        drawCircle(CopperAmber, radius = 4f, center = Offset(cx - 18f, cy))
        drawCircle(if (component.active) LiveGreen else SlateBorder, radius = 4f, center = Offset(cx + 18f, cy - 10f))
        drawCircle(if (!component.active) LiveGreen else SlateBorder, radius = 4f, center = Offset(cx + 18f, cy + 10f))
        val targetY = if (component.active) cy - 10f else cy + 10f
        drawLine(
          color = CopperAmber,
          start = Offset(cx - 18f, cy),
          end = Offset(cx + 18f, targetY),
          strokeWidth = 3.5f,
          cap = StrokeCap.Round,
        )
      }

      ComponentType.PUSH_NO -> {
        val btnColor = if (component.active) Color(0xFF4ADE80) else LiveGreen
        drawCircle(color = SlatePanel, radius = 17f, center = Offset(cx, cy))
        drawCircle(
          color = btnColor,
          radius = if (component.active) 11f else 13f,
          center = Offset(cx, cy),
        )
      }

      ComponentType.PUSH_NC -> {
        val btnColor = if (component.active) Color(0xFFFCA5A5) else FaultRed
        drawCircle(color = SlatePanel, radius = 17f, center = Offset(cx, cy))
        drawCircle(
          color = btnColor,
          radius = if (component.active) 11f else 13f,
          center = Offset(cx, cy),
        )
      }

      ComponentType.CONTACTOR -> {
        // Magnetic coil box + 4 moving contact bridges
        val coilColor = if (activeLive) LiveGreen else SlateBorder
        drawRoundRect(
          color = coilColor.copy(alpha = 0.25f),
          topLeft = Offset(cx - 64f, cy - 16f),
          size = Size(24f, 32f),
          cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
          color = coilColor,
          topLeft = Offset(cx - 64f, cy - 16f),
          size = Size(24f, 32f),
          cornerRadius = CornerRadius(4f, 4f),
          style = Stroke(width = 2f),
        )
        // Moving contacts L1, L2, L3, Aux 13-14
        val bridgeY = if (activeLive) cy else cy - 8f
        for (i in 0..3) {
          val bx = cx - 22f + i * 26f
          drawLine(
            color = if (activeLive) CopperAmber else SlateBorder,
            start = Offset(bx - 6f, bridgeY),
            end = Offset(bx + 6f, bridgeY),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
          )
        }
      }

      ComponentType.RELAY_TIMER -> {
        val r = 18f
        drawCircle(
          color = if (component.timerReady && simulationEnabled) LiveGreen else ElectricCyan,
          radius = r,
          center = Offset(cx, cy),
          style = Stroke(width = 3f),
        )
        val sweep = if (simulationEnabled && component.energized) {
          (component.timerElapsedMs / 2000f) * 360f
        } else 0f
        if (sweep > 0f) {
          drawArc(
            color = CopperAmber,
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = Offset(cx - r + 4f, cy - r + 4f),
            size = Size((r - 4f) * 2, (r - 4f) * 2),
          )
        }
      }

      ComponentType.THERMAL_OVERLOAD -> {
        val color = if (component.tripped) FaultRed else LiveGreen
        drawRoundRect(
          color = color.copy(alpha = 0.2f),
          topLeft = Offset(cx - 24f, cy - 12f),
          size = Size(48f, 24f),
          cornerRadius = CornerRadius(6f, 6f),
        )
        drawCircle(color = color, radius = 6f, center = Offset(cx, cy))
      }

      ComponentType.LAMP_AC -> {
        val radius = 18f
        if (activeLive) {
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(CopperAmberLight, CopperAmber.copy(alpha = 0.45f), Color.Transparent),
              center = Offset(cx, cy),
              radius = 36f,
            ),
            radius = 36f,
            center = Offset(cx, cy),
          )
          drawCircle(color = CopperAmberLight, radius = radius, center = Offset(cx, cy))
        } else {
          drawCircle(color = SlatePanel, radius = radius, center = Offset(cx, cy))
          drawCircle(
            color = SlateBorder,
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 2f),
          )
        }
      }

      ComponentType.STOP_KONTAK -> {
        val ringColor = if (activeLive) LiveGreen else SlateBorder
        drawCircle(color = SlatePanel, radius = 19f, center = Offset(cx, cy))
        drawCircle(color = ringColor, radius = 19f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
        drawCircle(color = if (activeLive) CopperAmber else SlateBorder, radius = 3.5f, center = Offset(cx - 7f, cy))
        drawCircle(color = if (activeLive) ElectricCyan else SlateBorder, radius = 3.5f, center = Offset(cx + 7f, cy))
      }

      ComponentType.MOTOR_1P, ComponentType.MOTOR_3P -> {
        val radius = 20f
        val ringColor = when (component.motorDirection) {
          MotorDirection.FORWARD -> LiveGreen
          MotorDirection.REVERSE -> ElectricCyan
          MotorDirection.PHASE_FAULT -> FaultRed
          MotorDirection.STOPPED -> SlateBorder
        }
        drawCircle(color = SlatePanel, radius = radius, center = Offset(cx, cy))
        drawCircle(color = ringColor, radius = radius, center = Offset(cx, cy), style = Stroke(width = 3f))

        val angle = when {
          !simulationEnabled -> 0f
          component.motorDirection == MotorDirection.FORWARD -> motorAngle
          component.motorDirection == MotorDirection.REVERSE -> -motorAngle
          else -> 0f
        }
        rotate(degrees = angle, pivot = Offset(cx, cy)) {
          drawLine(
            color = if (activeLive) CopperAmberLight else SlateBorder,
            start = Offset(cx - 12f, cy),
            end = Offset(cx + 12f, cy),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = if (activeLive) CopperAmberLight else SlateBorder,
            start = Offset(cx, cy - 12f),
            end = Offset(cx, cy + 12f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
          )
        }
      }

      ComponentType.BUZZER -> {
        val color = if (activeLive) FaultRed else SlateBorder
        drawCircle(color = SlatePanel, radius = 14f, center = Offset(cx, cy))
        drawCircle(color = color, radius = 7f, center = Offset(cx, cy))
        if (activeLive) {
          drawCircle(
            color = FaultRed.copy(alpha = 0.55f),
            radius = 22f,
            center = Offset(cx, cy),
            style = Stroke(width = 2f),
          )
        }
      }
    }
  }
}
