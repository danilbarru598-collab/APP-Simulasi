package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ControlOrange
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.FaultRed
import com.example.ui.theme.GroundYellowGreen
import com.example.ui.theme.NeutralBlue
import com.example.ui.theme.PhaseBlack

enum class ComponentCategory(val labelId: String) {
  POWER("Sumber Daya"),
  PROTECTION("Proteksi & Sakelar"),
  CONTROL("Kontrol Industri"),
  LOAD("Beban & Indikator"),
}

enum class ComponentType(
  val title: String,
  val shortTag: String,
  val category: ComponentCategory,
  val widthDp: Float,
  val heightDp: Float,
  val description: String,
) {
  POWER_1P(
    title = "Sumber PLN 1 Fasa",
    shortTag = "PLN 1Φ",
    category = ComponentCategory.POWER,
    widthDp = 128f,
    heightDp = 82f,
    description = "Sumber listrik 220V AC (Fasa L, Netral N, Ground PE).",
  ),
  POWER_3P(
    title = "Sumber 3 Fasa",
    shortTag = "PLN 3Φ",
    category = ComponentCategory.POWER,
    widthDp = 166f,
    heightDp = 86f,
    description = "Sumber industri 380V/220V AC (R/L1, S/L2, T/L3, N, PE).",
  ),
  DC_PSU(
    title = "Power Supply 24V DC",
    shortTag = "24V DC",
    category = ComponentCategory.POWER,
    widthDp = 118f,
    heightDp = 82f,
    description = "Catu daya kontrol +24V DC dan 0V.",
  ),
  MCB_1P(
    title = "MCB 1 Pole 16A",
    shortTag = "MCB 1P",
    category = ComponentCategory.PROTECTION,
    widthDp = 96f,
    heightDp = 112f,
    description = "Pemutus arus otomatis terhadap beban lebih dan korsleting.",
  ),
  MCB_3P(
    title = "MCB 3 Pole 25A",
    shortTag = "MCB 3P",
    category = ComponentCategory.PROTECTION,
    widthDp = 136f,
    heightDp = 114f,
    description = "Pemutus 3 fasa serentak untuk proteksi motor & panel.",
  ),
  SWITCH_SINGLE(
    title = "Saklar Tunggal",
    shortTag = "SAKLAR",
    category = ComponentCategory.PROTECTION,
    widthDp = 96f,
    heightDp = 98f,
    description = "Saklar ON/OFF satu kutub untuk penerangan dasar.",
  ),
  SWITCH_TUKAR(
    title = "Saklar Tukar (Hotel)",
    shortTag = "TUKAR",
    category = ComponentCategory.PROTECTION,
    widthDp = 116f,
    heightDp = 104f,
    description = "Saklar SPDT (COM, L1, L2) untuk kendali lampu dari 2 titik.",
  ),
  PUSH_NO(
    title = "Push Button Start (NO)",
    shortTag = "START",
    category = ComponentCategory.CONTROL,
    widthDp = 104f,
    heightDp = 98f,
    description = "Tombol hijau Normally Open (3-4), terhubung saat ditekan.",
  ),
  PUSH_NC(
    title = "Push Button Stop (NC)",
    shortTag = "STOP",
    category = ComponentCategory.CONTROL,
    widthDp = 104f,
    heightDp = 98f,
    description = "Tombol merah Normally Closed (1-2), memutus arus saat ditekan.",
  ),
  CONTACTOR(
    title = "Kontaktor Magnetik",
    shortTag = "KM",
    category = ComponentCategory.CONTROL,
    widthDp = 166f,
    heightDp = 132f,
    description = "Saklar elektromagnetik dengan koil A1-A2, kontak utama & bantu NO/NC.",
  ),
  RELAY_TIMER(
    title = "Timer On-Delay (TDR)",
    shortTag = "TIMER",
    category = ComponentCategory.CONTROL,
    widthDp = 134f,
    heightDp = 118f,
    description = "Relay penunda waktu (2 detik) dengan koil 2-7 dan kontak NO/NC.",
  ),
  THERMAL_OVERLOAD(
    title = "Thermal Overload (TOR)",
    shortTag = "TOR",
    category = ComponentCategory.PROTECTION,
    widthDp = 118f,
    heightDp = 102f,
    description = "Proteksi beban lebih dengan kontak bantu 95-96 NC dan 97-98 NO.",
  ),
  LAMP_AC(
    title = "Lampu Indikator / Bohlam",
    shortTag = "LAMPU",
    category = ComponentCategory.LOAD,
    widthDp = 100f,
    heightDp = 108f,
    description = "Beban lampu 220V AC (20W) dengan terminal X1 dan X2.",
  ),
  STOP_KONTAK(
    title = "Stop Kontak (L-N-PE)",
    shortTag = "OUTLET",
    category = ComponentCategory.LOAD,
    widthDp = 118f,
    heightDp = 102f,
    description = "Terminal soket 220V AC dengan grounding pengaman PE.",
  ),
  MOTOR_1P(
    title = "Motor 1 Fasa",
    shortTag = "MOTOR 1Φ",
    category = ComponentCategory.LOAD,
    widthDp = 122f,
    heightDp = 116f,
    description = "Motor induksi 1 fasa 220V AC (U1-U2) berputar saat bertegangan.",
  ),
  MOTOR_3P(
    title = "Motor 3 Fasa (F/R)",
    shortTag = "MOTOR 3Φ",
    category = ComponentCategory.LOAD,
    widthDp = 142f,
    heightDp = 124f,
    description = "Motor 3 fasa 380V (U1-V1-W1) mendeteksi urutan fasa Maju/Mundur.",
  ),
  BUZZER(
    title = "Buzzer Alarm",
    shortTag = "BUZZER",
    category = ComponentCategory.LOAD,
    widthDp = 100f,
    heightDp = 98f,
    description = "Indikator suara alarm untuk sinyal gangguan atau status aktif.",
  ),
}

enum class WireColorType(
  val label: String,
  val color: Color,
  val code: String,
) {
  PHASE_L1("Fasa L1 (R)", FaultRed, "L1"),
  PHASE_L2("Fasa L2 (S)", CopperAmber, "L2"),
  PHASE_L3("Fasa L3 (T)", PhaseBlack, "L3"),
  NEUTRAL("Netral (N)", NeutralBlue, "N"),
  GROUND("Ground (PE)", GroundYellowGreen, "PE"),
  CONTROL("Kabel Kontrol", ControlOrange, "CTRL"),
}

enum class TerminalPlacement {
  TOP,
  BOTTOM,
}

data class TerminalSpec(
  val id: String,
  val label: String,
  val placement: TerminalPlacement,
  val fractionX: Float,
)

fun ComponentType.terminals(): List<TerminalSpec> = when (this) {
  ComponentType.POWER_1P -> listOf(
    TerminalSpec("L", "L", TerminalPlacement.BOTTOM, 0.22f),
    TerminalSpec("N", "N", TerminalPlacement.BOTTOM, 0.52f),
    TerminalSpec("PE", "PE", TerminalPlacement.BOTTOM, 0.80f),
  )
  ComponentType.POWER_3P -> listOf(
    TerminalSpec("R", "R", TerminalPlacement.BOTTOM, 0.14f),
    TerminalSpec("S", "S", TerminalPlacement.BOTTOM, 0.32f),
    TerminalSpec("T", "T", TerminalPlacement.BOTTOM, 0.50f),
    TerminalSpec("N", "N", TerminalPlacement.BOTTOM, 0.68f),
    TerminalSpec("PE", "PE", TerminalPlacement.BOTTOM, 0.86f),
  )
  ComponentType.DC_PSU -> listOf(
    TerminalSpec("POS", "+24V", TerminalPlacement.BOTTOM, 0.30f),
    TerminalSpec("NEG", "0V", TerminalPlacement.BOTTOM, 0.70f),
  )
  ComponentType.MCB_1P -> listOf(
    TerminalSpec("IN", "1", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("OUT", "2", TerminalPlacement.BOTTOM, 0.50f),
  )
  ComponentType.MCB_3P -> listOf(
    TerminalSpec("L1_IN", "1", TerminalPlacement.TOP, 0.22f),
    TerminalSpec("L2_IN", "3", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("L3_IN", "5", TerminalPlacement.TOP, 0.78f),
    TerminalSpec("L1_OUT", "2", TerminalPlacement.BOTTOM, 0.22f),
    TerminalSpec("L2_OUT", "4", TerminalPlacement.BOTTOM, 0.50f),
    TerminalSpec("L3_OUT", "6", TerminalPlacement.BOTTOM, 0.78f),
  )
  ComponentType.SWITCH_SINGLE -> listOf(
    TerminalSpec("IN", "IN", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("OUT", "OUT", TerminalPlacement.BOTTOM, 0.50f),
  )
  ComponentType.SWITCH_TUKAR -> listOf(
    TerminalSpec("COM", "COM", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("L1", "L1", TerminalPlacement.BOTTOM, 0.28f),
    TerminalSpec("L2", "L2", TerminalPlacement.BOTTOM, 0.72f),
  )
  ComponentType.PUSH_NO -> listOf(
    TerminalSpec("3", "3", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("4", "4", TerminalPlacement.BOTTOM, 0.50f),
  )
  ComponentType.PUSH_NC -> listOf(
    TerminalSpec("1", "1", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("2", "2", TerminalPlacement.BOTTOM, 0.50f),
  )
  ComponentType.CONTACTOR -> listOf(
    TerminalSpec("A1", "A1", TerminalPlacement.TOP, 0.13f),
    TerminalSpec("L1", "L1", TerminalPlacement.TOP, 0.31f),
    TerminalSpec("L2", "L2", TerminalPlacement.TOP, 0.49f),
    TerminalSpec("L3", "L3", TerminalPlacement.TOP, 0.67f),
    TerminalSpec("13", "13", TerminalPlacement.TOP, 0.85f),
    TerminalSpec("A2", "A2", TerminalPlacement.BOTTOM, 0.13f),
    TerminalSpec("T1", "T1", TerminalPlacement.BOTTOM, 0.31f),
    TerminalSpec("T2", "T2", TerminalPlacement.BOTTOM, 0.49f),
    TerminalSpec("T3", "T3", TerminalPlacement.BOTTOM, 0.67f),
    TerminalSpec("14", "14", TerminalPlacement.BOTTOM, 0.85f),
  )
  ComponentType.RELAY_TIMER -> listOf(
    TerminalSpec("2", "2+", TerminalPlacement.TOP, 0.22f),
    TerminalSpec("1", "COM", TerminalPlacement.TOP, 0.56f),
    TerminalSpec("7", "7-", TerminalPlacement.BOTTOM, 0.22f),
    TerminalSpec("3", "NO", TerminalPlacement.BOTTOM, 0.54f),
    TerminalSpec("4", "NC", TerminalPlacement.BOTTOM, 0.82f),
  )
  ComponentType.THERMAL_OVERLOAD -> listOf(
    TerminalSpec("95", "95", TerminalPlacement.TOP, 0.30f),
    TerminalSpec("97", "97", TerminalPlacement.TOP, 0.70f),
    TerminalSpec("96", "96", TerminalPlacement.BOTTOM, 0.30f),
    TerminalSpec("98", "98", TerminalPlacement.BOTTOM, 0.70f),
  )
  ComponentType.LAMP_AC -> listOf(
    TerminalSpec("X1", "X1", TerminalPlacement.TOP, 0.32f),
    TerminalSpec("X2", "X2", TerminalPlacement.TOP, 0.68f),
  )
  ComponentType.STOP_KONTAK -> listOf(
    TerminalSpec("L", "L", TerminalPlacement.TOP, 0.22f),
    TerminalSpec("PE", "PE", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("N", "N", TerminalPlacement.TOP, 0.78f),
  )
  ComponentType.MOTOR_1P -> listOf(
    TerminalSpec("U1", "U1", TerminalPlacement.TOP, 0.32f),
    TerminalSpec("U2", "U2", TerminalPlacement.TOP, 0.68f),
  )
  ComponentType.MOTOR_3P -> listOf(
    TerminalSpec("U1", "U1", TerminalPlacement.TOP, 0.22f),
    TerminalSpec("V1", "V1", TerminalPlacement.TOP, 0.50f),
    TerminalSpec("W1", "W1", TerminalPlacement.TOP, 0.78f),
  )
  ComponentType.BUZZER -> listOf(
    TerminalSpec("POS", "+", TerminalPlacement.TOP, 0.32f),
    TerminalSpec("NEG", "-", TerminalPlacement.TOP, 0.68f),
  )
}

enum class MotorDirection {
  STOPPED,
  FORWARD,
  REVERSE,
  PHASE_FAULT,
}

data class CircuitComponent(
  val id: String,
  val type: ComponentType,
  val label: String,
  val x: Float,
  val y: Float,
  val active: Boolean = true,
  val tripped: Boolean = false,
  val energized: Boolean = false,
  val timerElapsedMs: Long = 0L,
  val timerReady: Boolean = false,
  val motorDirection: MotorDirection = MotorDirection.STOPPED,
  val statusText: String = "",
)

data class WireConnection(
  val id: String,
  val fromComponentId: String,
  val fromTerminalId: String,
  val toComponentId: String,
  val toTerminalId: String,
  val colorType: WireColorType,
)

enum class PotentialType(val displayLabel: String, val volts: Int) {
  L1("Fasa R/L1 (220V)", 220),
  L2("Fasa S/L2 (220V)", 220),
  L3("Fasa T/L3 (220V)", 220),
  N("Netral (0V)", 0),
  PE("Ground PE (0V)", 0),
  DC_POS("DC +24V", 24),
  DC_NEG("DC 0V", 0),
  FLOATING("Tidak Bertegangan", 0),
  SHORT("KORSLETING!", 0),
}

data class TerminalReading(
  val componentId: String,
  val terminalId: String,
  val potential: PotentialType,
  val isLive: Boolean,
)

data class CircuitDiagnostics(
  val shortCircuitDetected: Boolean = false,
  val shortCircuitMessage: String = "",
  val totalCurrentAmps: Double = 0.0,
  val totalPowerWatts: Int = 0,
  val activeLoadsCount: Int = 0,
  val energizedWireIds: Set<String> = emptySet(),
  val terminalReadings: Map<Pair<String, String>, TerminalReading> = emptyMap(),
)

enum class WorkbenchTool {
  MOVE_INTERACT,
  WIRE,
  TEST_PEN,
  DELETE,
}

enum class CircuitCategory(val label: String) {
  RESIDENTIAL("Instalasi Rumah"),
  INDUSTRIAL("Kontrol Industri"),
  SANDBOX("Sandbox Bebas"),
}

data class SimulationResult(
  val components: List<CircuitComponent>,
  val diagnostics: CircuitDiagnostics,
)
