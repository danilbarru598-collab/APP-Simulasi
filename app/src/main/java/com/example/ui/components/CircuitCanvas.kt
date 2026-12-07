package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CircuitComponent
import com.example.model.CircuitDiagnostics
import com.example.model.ComponentType
import com.example.model.MotorDirection
import com.example.model.PotentialType
import com.example.model.TerminalPlacement
import com.example.model.TerminalSpec
import com.example.model.WireConnection
import com.example.model.WorkbenchTool
import com.example.model.terminals
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.CopperAmberLight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FaultRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateDeep
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlatePanel
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CircuitCanvas(
  components: List<CircuitComponent>,
  wires: List<WireConnection>,
  diagnostics: CircuitDiagnostics,
  simulationEnabled: Boolean,
  activeTool: WorkbenchTool,
  pendingTerminal: Pair<String, String>?,
  onMoveComponent: (String, Float, Float) -> Unit,
  onTapComponent: (String) -> Unit,
  onTapTerminal: (String, String) -> Unit,
  onTapWire: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  var scale by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }

  val infiniteTransition = rememberInfiniteTransition(label = "circuit_anim")
  val dashPhase by infiniteTransition.animateFloat(
    initialValue = 24f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 650, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "dash_phase",
  )
  val motorAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "motor_angle",
  )

  fun terminalWorldPx(comp: CircuitComponent, term: TerminalSpec): Offset {
    val wPx = with(density) { comp.type.widthDp.dp.toPx() }
    val hPx = with(density) { comp.type.heightDp.dp.toPx() }
    val xPx = with(density) { comp.x.dp.toPx() } + wPx * term.fractionX
    val yPx = with(density) { comp.y.dp.toPx() } + when (term.placement) {
      TerminalPlacement.TOP -> with(density) { 4.dp.toPx() }
      TerminalPlacement.BOTTOM -> hPx - with(density) { 4.dp.toPx() }
    }
    return Offset(xPx, yPx)
  }

  val compMap = remember(components) { components.associateBy { it.id } }

  Box(
    modifier = modifier
      .fillMaxSize()
      .clipToBounds()
      .background(SlateDeep)
      .pointerInput(activeTool, wires, components) {
        detectTransformGestures { _, pan, zoom, _ ->
          val newScale = (scale * zoom).coerceIn(0.65f, 2.0f)
          scale = newScale
          panOffset = Offset(
            x = (panOffset.x + pan.x).coerceIn(-600f, 600f),
            y = (panOffset.y + pan.y).coerceIn(-600f, 600f),
          )
        }
      }
      .pointerInput(activeTool, wires, components, scale, panOffset) {
        if (activeTool == WorkbenchTool.DELETE || activeTool == WorkbenchTool.TEST_PEN) {
          detectTapGestures { tapPos ->
            // Convert screen tap to world coordinates
            val worldTap = Offset(
              (tapPos.x - panOffset.x) / scale,
              (tapPos.y - panOffset.y) / scale,
            )
            val hitWire = wires.firstOrNull { wire ->
              val c1 = compMap[wire.fromComponentId] ?: return@firstOrNull false
              val c2 = compMap[wire.toComponentId] ?: return@firstOrNull false
              val t1 = c1.type.terminals().find { it.id == wire.fromTerminalId } ?: return@firstOrNull false
              val t2 = c2.type.terminals().find { it.id == wire.toTerminalId } ?: return@firstOrNull false
              val p1 = terminalWorldPx(c1, t1)
              val p2 = terminalWorldPx(c2, t2)
              distanceToWireApprox(worldTap, p1, p2) < 36f
            }
            if (hitWire != null) {
              onTapWire(hitWire.id)
            }
          }
        }
      },
  ) {
    // Background technical engineering grid
    Canvas(modifier = Modifier.fillMaxSize()) {
      val gridStep = 24.dp.toPx() * scale
      val offsetX = panOffset.x % gridStep
      val offsetY = panOffset.y % gridStep
      var x = offsetX
      while (x < size.width) {
        drawLine(
          color = Color(0x1638BDF8),
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = 1f,
        )
        x += gridStep
      }
      var y = offsetY
      while (y < size.height) {
        drawLine(
          color = Color(0x1638BDF8),
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1f,
        )
        y += gridStep
      }
    }

    // Zoomable & pannable world container
    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          translationX = panOffset.x
          translationY = panOffset.y
          scaleX = scale
          scaleY = scale
          transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
        },
    ) {
      // Layer 1: Insulated Wires & Live Current Animation
      Canvas(modifier = Modifier.fillMaxSize()) {
        wires.forEachIndexed { idx, wire ->
          val c1 = compMap[wire.fromComponentId] ?: return@forEachIndexed
          val c2 = compMap[wire.toComponentId] ?: return@forEachIndexed
          val t1 = c1.type.terminals().find { it.id == wire.fromTerminalId } ?: return@forEachIndexed
          val t2 = c2.type.terminals().find { it.id == wire.toTerminalId } ?: return@forEachIndexed
          val start = terminalWorldPx(c1, t1)
          val end = terminalWorldPx(c2, t2)

          val laneOffset = ((idx % 5) - 2) * 8.dp.toPx()
          val path = buildWirePath(start, end, t1.placement, t2.placement, laneOffset)
          val isEnergized = simulationEnabled && diagnostics.energizedWireIds.contains(wire.id)

          // Shadow / insulation sheath
          drawPath(
            path = path,
            color = Color(0xAA020617),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          // Base wire color
          drawPath(
            path = path,
            color = wire.colorType.color.copy(alpha = if (isEnergized) 1f else 0.78f),
            style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          // Animated current pulses if live
          if (isEnergized) {
            drawPath(
              path = path,
              color = Color.White.copy(alpha = 0.85f),
              style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), dashPhase),
              ),
            )
          }
          // Terminal crimp ring endpoints
          drawCircle(color = CopperAmberLight, radius = 4.dp.toPx(), center = start)
          drawCircle(color = CopperAmberLight, radius = 4.dp.toPx(), center = end)
        }
      }

      // Layer 2: Interactive Electrical Components
      components.forEach { comp ->
        ComponentNodeView(
          component = comp,
          diagnostics = diagnostics,
          simulationEnabled = simulationEnabled,
          activeTool = activeTool,
          pendingTerminal = pendingTerminal,
          motorAngle = motorAngle,
          scale = scale,
          onDrag = { dxPx, dyPx ->
            val dxDp = with(density) { (dxPx / scale).toDp().value }
            val dyDp = with(density) { (dyPx / scale).toDp().value }
            onMoveComponent(comp.id, dxDp, dyDp)
          },
          onTapComponent = { onTapComponent(comp.id) },
          onTapTerminal = { termId -> onTapTerminal(comp.id, termId) },
        )
      }
    }

    // Reset zoom button when panned/zoomed
    if (scale != 1f || panOffset != Offset.Zero) {
      SmallFloatingActionButton(
        onClick = {
          scale = 1f
          panOffset = Offset.Zero
        },
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(12.dp),
        containerColor = SlateElevated,
        contentColor = CopperAmber,
      ) {
        Icon(
          imageVector = Icons.Filled.CenterFocusStrong,
          contentDescription = "Reset posisi kanvas",
        )
      }
    }
  }
}

private fun buildWirePath(
  start: Offset,
  end: Offset,
  fromPlace: TerminalPlacement,
  toPlace: TerminalPlacement,
  laneOffset: Float,
): Path {
  val path = Path()
  path.moveTo(start.x, start.y)
  val stub = 22f
  val p1y = if (fromPlace == TerminalPlacement.TOP) start.y - stub else start.y + stub
  val p2y = if (toPlace == TerminalPlacement.TOP) end.y - stub else end.y + stub
  val midY = ((p1y + p2y) / 2f) + laneOffset

  if (abs(start.x - end.x) < 12f && fromPlace != toPlace) {
    path.lineTo(end.x, end.y)
  } else {
    path.lineTo(start.x, p1y)
    path.lineTo(start.x, midY)
    path.lineTo(end.x, midY)
    path.lineTo(end.x, p2y)
    path.lineTo(end.x, end.y)
  }
  return path
}

private fun distanceToWireApprox(tap: Offset, a: Offset, b: Offset): Float {
  val minX = minOf(a.x, b.x) - 24f
  val maxX = maxOf(a.x, b.x) + 24f
  val minY = minOf(a.y, b.y) - 24f
  val maxY = maxOf(a.y, b.y) + 24f
  if (tap.x !in minX..maxX || tap.y !in minY..maxY) return Float.MAX_VALUE
  val dx = b.x - a.x
  val dy = b.y - a.y
  val lenSq = dx * dx + dy * dy
  if (lenSq == 0f) return (tap - a).getDistance()
  val t = (((tap.x - a.x) * dx + (tap.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
  val proj = Offset(a.x + t * dx, a.y + t * dy)
  val directDist = (tap - proj).getDistance()
  // Also check orthogonal elbow midpoint distance
  val midY = (a.y + b.y) / 2f
  val elbowDist = if (abs(tap.y - midY) < 28f) abs(tap.y - midY) else Float.MAX_VALUE
  return minOf(directDist, elbowDist)
}

@Composable
private fun ComponentNodeView(
  component: CircuitComponent,
  diagnostics: CircuitDiagnostics,
  simulationEnabled: Boolean,
  activeTool: WorkbenchTool,
  pendingTerminal: Pair<String, String>?,
  motorAngle: Float,
  scale: Float,
  onDrag: (Float, Float) -> Unit,
  onTapComponent: () -> Unit,
  onTapTerminal: (String) -> Unit,
) {
  val density = LocalDensity.current
  val xPx = with(density) { component.x.dp.toPx() }.roundToInt()
  val yPx = with(density) { component.y.dp.toPx() }.roundToInt()
  val terminals = remember(component.type) { component.type.terminals() }
  val topTerminals = remember(terminals) { terminals.filter { it.placement == TerminalPlacement.TOP } }
  val bottomTerminals = remember(terminals) { terminals.filter { it.placement == TerminalPlacement.BOTTOM } }

  val borderColor = when {
    component.tripped -> FaultRed
    component.energized && simulationEnabled -> LiveGreen
    activeTool == WorkbenchTool.DELETE -> FaultRed.copy(alpha = 0.6f)
    else -> SlateBorder
  }

  Box(
    modifier = Modifier
      .offset { IntOffset(xPx, yPx) }
      .width(component.type.widthDp.dp)
      .height(component.type.heightDp.dp)
      .pointerInput(component.id, activeTool, scale) {
        if (activeTool == WorkbenchTool.MOVE_INTERACT) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            onDrag(dragAmount.x * scale, dragAmount.y * scale)
          }
        }
      },
  ) {
    // Component chassis
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .padding(vertical = 11.dp)
        .clip(RoundedCornerShape(12.dp))
        .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
        .clickable { onTapComponent() },
      color = SlateCard,
      tonalElevation = 4.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Header strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = component.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(
                when {
                  component.tripped -> FaultRed
                  component.energized && simulationEnabled -> LiveGreen
                  component.type.category == com.example.model.ComponentCategory.POWER && component.active -> CopperAmber
                  else -> SlateBorder
                }
              ),
          )
        }

        // Visual schematic body
        ComponentSymbolGraphic(
          component = component,
          simulationEnabled = simulationEnabled,
          motorAngle = motorAngle,
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        )

        // Status footer
        val footerText = when {
          component.tripped -> "TRIP! TAP RESET"
          component.statusText.isNotBlank() && simulationEnabled -> component.statusText
          component.type == ComponentType.MCB_1P || component.type == ComponentType.MCB_3P ->
            if (component.active) "ON" else "OFF"
          component.type == ComponentType.SWITCH_SINGLE -> if (component.active) "TUTUP" else "BUKA"
          component.type == ComponentType.SWITCH_TUKAR -> if (component.active) "-> L1" else "-> L2"
          component.type == ComponentType.PUSH_NO -> if (component.active) "DITEKAN" else "LEPAS"
          component.type == ComponentType.PUSH_NC -> if (component.active) "PUTUS" else "SAMBUNG"
          else -> component.type.shortTag
        }
        Text(
          text = footerText,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          color = when {
            component.tripped -> FaultRed
            component.energized && simulationEnabled -> LiveGreen
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
        )
      }
    }

    // Top screw terminals
    topTerminals.forEach { term ->
      TerminalLug(
        terminal = term,
        parentWidthDp = component.type.widthDp,
        parentHeightDp = component.type.heightDp,
        isTop = true,
        isPending = pendingTerminal == (component.id to term.id),
        readingPotential = diagnostics.terminalReadings[component.id to term.id]?.potential,
        simulationEnabled = simulationEnabled,
        onClick = { onTapTerminal(term.id) },
      )
    }

    // Bottom screw terminals
    bottomTerminals.forEach { term ->
      TerminalLug(
        terminal = term,
        parentWidthDp = component.type.widthDp,
        parentHeightDp = component.type.heightDp,
        isTop = false,
        isPending = pendingTerminal == (component.id to term.id),
        readingPotential = diagnostics.terminalReadings[component.id to term.id]?.potential,
        simulationEnabled = simulationEnabled,
        onClick = { onTapTerminal(term.id) },
      )
    }
  }
}

@Composable
private fun TerminalLug(
  terminal: TerminalSpec,
  parentWidthDp: Float,
  parentHeightDp: Float,
  isTop: Boolean,
  isPending: Boolean,
  readingPotential: PotentialType?,
  simulationEnabled: Boolean,
  onClick: () -> Unit,
) {
  val lugWidth = 26f
  val lugHeight = 22f
  val xDp = (parentWidthDp * terminal.fractionX) - (lugWidth / 2f)
  val yDp = if (isTop) 0f else (parentHeightDp - lugHeight)

  val isLive = simulationEnabled && (
    readingPotential == PotentialType.L1 ||
      readingPotential == PotentialType.L2 ||
      readingPotential == PotentialType.L3 ||
      readingPotential == PotentialType.DC_POS
    )
  val isShort = simulationEnabled && readingPotential == PotentialType.SHORT

  val bg = when {
    isPending -> ElectricCyan
    isShort -> FaultRed
    isLive -> CopperAmber
    else -> SlateElevated
  }
  val textColor = if (isPending || isLive || isShort) SlateDeep else Color(0xFFE2E8F0)

  Box(
    modifier = Modifier
      .offset(x = xDp.dp, y = yDp.dp)
      .size(width = lugWidth.dp, height = lugHeight.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .border(
        width = if (isPending) 2.dp else 1.dp,
        color = if (isPending) Color.White else SlateBorder,
        shape = RoundedCornerShape(6.dp),
      )
      .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = terminal.label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = textColor,
      maxLines = 1,
    )
  }
}
