package com.example.data

import com.example.model.CircuitCategory
import com.example.model.CircuitComponent
import com.example.model.ComponentType
import com.example.model.MotorDirection
import com.example.model.WireColorType
import com.example.model.WireConnection
import com.example.simulation.CircuitEngine

data class LabVerificationResult(
  val passed: Boolean,
  val score: Int,
  val feedback: String,
)

data class TrainingLab(
  val id: String,
  val number: Int,
  val title: String,
  val subtitle: String,
  val difficulty: String,
  val category: CircuitCategory,
  val objective: String,
  val wiringSteps: List<String>,
  val initialComponents: List<CircuitComponent>,
  val solutionWires: List<WireConnection>,
  val verify: (components: List<CircuitComponent>, wires: List<WireConnection>) -> LabVerificationResult,
)

object TrainingLabs {

  val allLabs: List<TrainingLab> = listOf(
    TrainingLab(
      id = "lab_1_saklar_tunggal",
      number = 1,
      title = "Saklar Tunggal & Lampu",
      subtitle = "Instalasi penerangan 1 fasa dasar dengan proteksi MCB",
      difficulty = "Dasar",
      category = CircuitCategory.RESIDENTIAL,
      objective = "Hubungkan sumber PLN 220V melalui MCB dan Saklar Tunggal agar lampu menyala saat saklar ON dan padam saat saklar OFF.",
      wiringSteps = listOf(
        "Hubungkan terminal L (PLN) ke terminal 1/IN (MCB 1P) dengan kabel Fasa Merah.",
        "Hubungkan terminal 2/OUT (MCB) ke IN (Saklar Tunggal).",
        "Hubungkan terminal OUT (Saklar) ke X1 (Lampu) dengan kabel Kontrol.",
        "Hubungkan terminal N (PLN) langsung ke X2 (Lampu) dengan kabel Netral Biru.",
      ),
      initialComponents = listOf(
        CircuitComponent("pln", ComponentType.POWER_1P, "PLN 220V", 50f, 35f, active = true),
        CircuitComponent("mcb", ComponentType.MCB_1P, "MCB 16A", 50f, 170f, active = true),
        CircuitComponent("sw", ComponentType.SWITCH_SINGLE, "Saklar S1", 210f, 175f, active = true),
        CircuitComponent("lamp", ComponentType.LAMP_AC, "Lampu L1", 210f, 330f),
      ),
      solutionWires = listOf(
        WireConnection("w1", "pln", "L", "mcb", "IN", WireColorType.PHASE_L1),
        WireConnection("w2", "mcb", "OUT", "sw", "IN", WireColorType.PHASE_L1),
        WireConnection("w3", "sw", "OUT", "lamp", "X1", WireColorType.CONTROL),
        WireConnection("w4", "pln", "N", "lamp", "X2", WireColorType.NEUTRAL),
      ),
      verify = { comps, wires ->
        val onTest = CircuitEngine.evaluate(
          comps.map {
            when (it.id) {
              "pln", "mcb", "sw" -> it.copy(active = true, tripped = false)
              else -> it
            }
          },
          wires,
          simulationEnabled = true,
        )
        val offTest = CircuitEngine.evaluate(
          comps.map {
            when (it.id) {
              "pln", "mcb" -> it.copy(active = true, tripped = false)
              "sw" -> it.copy(active = false)
              else -> it
            }
          },
          wires,
          simulationEnabled = true,
        )
        val lampOn = onTest.components.find { it.id == "lamp" }?.energized == true
        val lampOff = offTest.components.find { it.id == "lamp" }?.energized == false
        when {
          onTest.diagnostics.shortCircuitDetected -> LabVerificationResult(
            false, 20, "Terjadi korsleting! ${onTest.diagnostics.shortCircuitMessage}"
          )
          !lampOn -> LabVerificationResult(
            false, 40, "Lampu belum menyala saat MCB & Saklar ON. Periksa jalur Fasa dan Netral."
          )
          !lampOff -> LabVerificationResult(
            false, 65, "Lampu tetap menyala saat Saklar OFF. Pastikan Saklar memutus jalur Fasa."
          )
          else -> LabVerificationResult(
            true, 100, "Sempurna! Rangkaian Saklar Tunggal berfungsi aman sesuai standar PUIL."
          )
        }
      },
    ),

    TrainingLab(
      id = "lab_2_saklar_tukar",
      number = 2,
      title = "Saklar Tukar (Tangga/Hotel)",
      subtitle = "Mengendalikan 1 lampu dari 2 lokasi berbeda",
      difficulty = "Dasar",
      category = CircuitCategory.RESIDENTIAL,
      objective = "Rangkai dua buah Saklar Tukar (SPDT) agar kondisi lampu selalu berubah setiap salah satu saklar ditekan.",
      wiringSteps = listOf(
        "Hubungkan L (PLN) ke IN (MCB), lalu OUT (MCB) ke COM (Saklar Tukar 1).",
        "Hubungkan L1 (Tukar 1) ke L1 (Tukar 2), dan L2 (Tukar 1) ke L2 (Tukar 2).",
        "Hubungkan COM (Saklar Tukar 2) ke X1 (Lampu).",
        "Hubungkan N (PLN) langsung ke X2 (Lampu).",
      ),
      initialComponents = listOf(
        CircuitComponent("pln", ComponentType.POWER_1P, "PLN 220V", 40f, 35f, active = true),
        CircuitComponent("mcb", ComponentType.MCB_1P, "MCB 10A", 40f, 170f, active = true),
        CircuitComponent("sw1", ComponentType.SWITCH_TUKAR, "Tukar A", 190f, 165f, active = true),
        CircuitComponent("sw2", ComponentType.SWITCH_TUKAR, "Tukar B", 190f, 320f, active = true),
        CircuitComponent("lamp", ComponentType.LAMP_AC, "Lampu Tangga", 40f, 320f),
      ),
      solutionWires = listOf(
        WireConnection("w1", "pln", "L", "mcb", "IN", WireColorType.PHASE_L1),
        WireConnection("w2", "mcb", "OUT", "sw1", "COM", WireColorType.PHASE_L1),
        WireConnection("w3", "sw1", "L1", "sw2", "L1", WireColorType.CONTROL),
        WireConnection("w4", "sw1", "L2", "sw2", "L2", WireColorType.CONTROL),
        WireConnection("w5", "sw2", "COM", "lamp", "X1", WireColorType.CONTROL),
        WireConnection("w6", "pln", "N", "lamp", "X2", WireColorType.NEUTRAL),
      ),
      verify = { comps, wires ->
        fun runState(a: Boolean, b: Boolean) = CircuitEngine.evaluate(
          comps.map {
            when (it.id) {
              "pln", "mcb" -> it.copy(active = true, tripped = false)
              "sw1" -> it.copy(active = a)
              "sw2" -> it.copy(active = b)
              else -> it
            }
          },
          wires,
          simulationEnabled = true,
        )
        val s11 = runState(true, true)
        val s10 = runState(true, false)
        val s00 = runState(false, false)
        val s01 = runState(false, true)
        val l11 = s11.components.find { it.id == "lamp" }?.energized == true
        val l10 = s10.components.find { it.id == "lamp" }?.energized == true
        val l00 = s00.components.find { it.id == "lamp" }?.energized == true
        val l01 = s01.components.find { it.id == "lamp" }?.energized == true
        when {
          s11.diagnostics.shortCircuitDetected -> LabVerificationResult(
            false, 20, "Korsleting terdeteksi! Periksa jalur L1/L2 saklar tukar."
          )
          l11 && !l10 && l00 && !l01 -> LabVerificationResult(
            true, 100, "Luar biasa! Lampu tangga dapat dinyalakan & dimatikan dari kedua saklar."
          )
          else -> LabVerificationResult(
            false, 45, "Logika saklar tukar belum tepat. Pastikan kabel traveler L1-L1 dan L2-L2 terhubung."
          )
        }
      },
    ),

    TrainingLab(
      id = "lab_3_stop_kontak",
      number = 3,
      title = "Stop Kontak & Grounding PE",
      subtitle = "Instalasi sumber daya 220V lengkap dengan pembumian",
      difficulty = "Dasar",
      category = CircuitCategory.RESIDENTIAL,
      objective = "Pasang Stop Kontak 220V terproteksi MCB 16A beserta kabel Grounding (PE) dan uji tegangan dengan lampu uji.",
      wiringSteps = listOf(
        "Hubungkan L (PLN) -> IN (MCB) dan OUT (MCB) -> L (Stop Kontak).",
        "Hubungkan N (PLN) -> N (Stop Kontak) dengan kabel Biru.",
        "Hubungkan PE (PLN) -> PE (Stop Kontak) dengan kabel Ground Hijau-Kuning.",
        "Hubungkan L & N Stop Kontak ke X1 & X2 Lampu sebagai beban uji.",
      ),
      initialComponents = listOf(
        CircuitComponent("pln", ComponentType.POWER_1P, "PLN 220V", 45f, 35f, active = true),
        CircuitComponent("mcb", ComponentType.MCB_1P, "MCB 16A", 45f, 175f, active = true),
        CircuitComponent("outlet", ComponentType.STOP_KONTAK, "Stop Kontak", 200f, 180f),
        CircuitComponent("lamp", ComponentType.LAMP_AC, "Beban Uji", 200f, 330f),
      ),
      solutionWires = listOf(
        WireConnection("w1", "pln", "L", "mcb", "IN", WireColorType.PHASE_L1),
        WireConnection("w2", "mcb", "OUT", "outlet", "L", WireColorType.PHASE_L1),
        WireConnection("w3", "pln", "N", "outlet", "N", WireColorType.NEUTRAL),
        WireConnection("w4", "pln", "PE", "outlet", "PE", WireColorType.GROUND),
        WireConnection("w5", "outlet", "L", "lamp", "X1", WireColorType.PHASE_L1),
        WireConnection("w6", "outlet", "N", "lamp", "X2", WireColorType.NEUTRAL),
      ),
      verify = { comps, wires ->
        val res = CircuitEngine.evaluate(
          comps.map {
            if (it.id == "pln" || it.id == "mcb") it.copy(active = true, tripped = false) else it
          },
          wires,
          simulationEnabled = true,
        )
        val outlet = res.components.find { it.id == "outlet" }
        val lamp = res.components.find { it.id == "lamp" }
        when {
          res.diagnostics.shortCircuitDetected -> LabVerificationResult(
            false, 20, "Korsleting! Jangan gabungkan PE atau N dengan Fasa."
          )
          outlet?.energized == true && outlet.statusText == "220V + PE" && lamp?.energized == true ->
            LabVerificationResult(true, 100, "Bagus! Stop kontak 220V aktif dengan proteksi MCB dan grounding PE.")
          outlet?.energized == true ->
            LabVerificationResult(false, 70, "Stop kontak sudah 220V namun kabel Ground (PE) atau beban uji belum terhubung.")
          else ->
            LabVerificationResult(false, 35, "Stop kontak belum bertegangan 220V. Cek sambungan MCB, Fasa, dan Netral.")
        }
      },
    ),

    TrainingLab(
      id = "lab_4_dol_kontaktor",
      number = 4,
      title = "Starter DOL + Self-Holding",
      subtitle = "Rangkaian kontrol motor industri dengan pengunci otomatis",
      difficulty = "Menengah",
      category = CircuitCategory.INDUSTRIAL,
      objective = "Rangkai kontrol Direct On Line (DOL): tekan START sesaat untuk mengunci kontaktor (13-14) dan memutar Motor 1Φ; tekan STOP untuk mematikan.",
      wiringSteps = listOf(
        "Hubungkan L (PLN) -> MCB IN, lalu MCB OUT -> terminal 1 (STOP NC) dan L1 (Kontaktor).",
        "Hubungkan terminal 2 (STOP) -> terminal 3 (START NO) & terminal 13 (Kontaktor).",
        "Hubungkan terminal 4 (START) & terminal 14 (Kontaktor) ke koil A1 (Kontaktor).",
        "Hubungkan N (PLN) ke A2 (Kontaktor) dan L2 (Kontaktor).",
        "Hubungkan T1 -> U1 Motor dan T2 -> U2 Motor.",
      ),
      initialComponents = listOf(
        CircuitComponent("pln", ComponentType.POWER_1P, "PLN 220V", 30f, 30f, active = true),
        CircuitComponent("mcb", ComponentType.MCB_1P, "MCB 16A", 30f, 155f, active = true),
        CircuitComponent("stop", ComponentType.PUSH_NC, "STOP (NC)", 170f, 30f, active = false),
        CircuitComponent("start", ComponentType.PUSH_NO, "START (NO)", 170f, 155f, active = false),
        CircuitComponent("km", ComponentType.CONTACTOR, "Kontaktor KM1", 150f, 300f),
        CircuitComponent("motor", ComponentType.MOTOR_1P, "Motor 1Φ", 20f, 310f),
      ),
      solutionWires = listOf(
        WireConnection("w1", "pln", "L", "mcb", "IN", WireColorType.PHASE_L1),
        WireConnection("w2", "mcb", "OUT", "stop", "1", WireColorType.PHASE_L1),
        WireConnection("w3", "stop", "2", "start", "3", WireColorType.CONTROL),
        WireConnection("w4", "start", "4", "km", "A1", WireColorType.CONTROL),
        WireConnection("w5", "stop", "2", "km", "13", WireColorType.CONTROL),
        WireConnection("w6", "km", "14", "km", "A1", WireColorType.CONTROL),
        WireConnection("w7", "pln", "N", "km", "A2", WireColorType.NEUTRAL),
        WireConnection("w8", "mcb", "OUT", "km", "L1", WireColorType.PHASE_L1),
        WireConnection("w9", "km", "T1", "motor", "U1", WireColorType.PHASE_L1),
        WireConnection("w10", "pln", "N", "km", "L2", WireColorType.NEUTRAL),
        WireConnection("w11", "km", "T2", "motor", "U2", WireColorType.NEUTRAL),
      ),
      verify = { comps, wires ->
        // Step 1: Press START
        val pressedStart = CircuitEngine.evaluate(
          comps.map {
            when (it.id) {
              "pln", "mcb" -> it.copy(active = true, tripped = false)
              "start" -> it.copy(active = true)
              "stop" -> it.copy(active = false)
              else -> it
            }
          },
          wires,
          simulationEnabled = true,
        )
        // Step 2: Release START (self-holding test!)
        val releasedStart = CircuitEngine.evaluate(
          pressedStart.components.map {
            if (it.id == "start") it.copy(active = false) else it
          },
          wires,
          simulationEnabled = true,
        )
        // Step 3: Press STOP
        val pressedStop = CircuitEngine.evaluate(
          releasedStart.components.map {
            if (it.id == "stop") it.copy(active = true) else it
          },
          wires,
          simulationEnabled = true,
        )
        val latched = releasedStart.components.find { it.id == "km" }?.energized == true
        val motorRan = releasedStart.components.find { it.id == "motor" }?.energized == true
        val stopped = pressedStop.components.find { it.id == "km" }?.energized == false
        when {
          pressedStart.diagnostics.shortCircuitDetected -> LabVerificationResult(
            false, 20, "Korsleting terdeteksi! Periksa koil A1-A2 dan kontak utama."
          )
          !latched -> LabVerificationResult(
            false, 45, "Kontaktor tidak mengunci (self-holding) setelah tombol START dilepas. Hubungkan kontak bantu 13-14 paralel dengan START."
          )
          !motorRan -> LabVerificationResult(
            false, 70, "Kontaktor aktif, tetapi Motor 1Φ belum berputar. Cek jalur daya L1-T1 dan L2-T2."
          )
          !stopped -> LabVerificationResult(
            false, 80, "Tombol STOP tidak memutus koil kontaktor."
          )
          else -> LabVerificationResult(
            true, 100, "Hebat! Rangkaian DOL + pengunci Self-Holding dan kontrol motor bekerja sempurna."
          )
        }
      },
    ),

    TrainingLab(
      id = "lab_5_motor_3p",
      number = 5,
      title = "Motor 3 Fasa & Urutan Fasa",
      subtitle = "Kendali daya 380V AC dengan MCB 3 Pole dan Kontaktor",
      difficulty = "Lanjut",
      category = CircuitCategory.INDUSTRIAL,
      objective = "Alirkan sumber 3 Fasa (R, S, T) melalui MCB 3P dan Kontaktor menuju Motor 3 Fasa agar berputar Maju (CW) saat saklar kontrol aktif.",
      wiringSteps = listOf(
        "Hubungkan R, S, T (PLN 3Φ) ke terminal 1, 3, 5 (MCB 3P).",
        "Hubungkan keluaran 2, 4, 6 (MCB 3P) ke L1, L2, L3 (Kontaktor).",
        "Hubungkan T1, T2, T3 (Kontaktor) ke U1, V1, W1 (Motor 3Φ).",
        "Hubungkan kontrol koil A1 melalui Saklar ke salah satu fasa MCB OUT, dan A2 ke Netral (N).",
      ),
      initialComponents = listOf(
        CircuitComponent("pln3", ComponentType.POWER_3P, "PLN 380V", 25f, 25f, active = true),
        CircuitComponent("mcb3", ComponentType.MCB_3P, "MCB 3P", 25f, 145f, active = true),
        CircuitComponent("sw", ComponentType.SWITCH_SINGLE, "Saklar Kontrol", 225f, 25f, active = true),
        CircuitComponent("km", ComponentType.CONTACTOR, "Kontaktor 3Φ", 195f, 150f),
        CircuitComponent("motor3", ComponentType.MOTOR_3P, "Motor 3Φ", 110f, 315f),
      ),
      solutionWires = listOf(
        WireConnection("w1", "pln3", "R", "mcb3", "L1_IN", WireColorType.PHASE_L1),
        WireConnection("w2", "pln3", "S", "mcb3", "L2_IN", WireColorType.PHASE_L2),
        WireConnection("w3", "pln3", "T", "mcb3", "L3_IN", WireColorType.PHASE_L3),
        WireConnection("w4", "mcb3", "L1_OUT", "km", "L1", WireColorType.PHASE_L1),
        WireConnection("w5", "mcb3", "L2_OUT", "km", "L2", WireColorType.PHASE_L2),
        WireConnection("w6", "mcb3", "L3_OUT", "km", "L3", WireColorType.PHASE_L3),
        WireConnection("w7", "km", "T1", "motor3", "U1", WireColorType.PHASE_L1),
        WireConnection("w8", "km", "T2", "motor3", "V1", WireColorType.PHASE_L2),
        WireConnection("w9", "km", "T3", "motor3", "W1", WireColorType.PHASE_L3),
        WireConnection("w10", "mcb3", "L1_OUT", "sw", "IN", WireColorType.CONTROL),
        WireConnection("w11", "sw", "OUT", "km", "A1", WireColorType.CONTROL),
        WireConnection("w12", "pln3", "N", "km", "A2", WireColorType.NEUTRAL),
      ),
      verify = { comps, wires ->
        val res = CircuitEngine.evaluate(
          comps.map {
            if (it.id == "pln3" || it.id == "mcb3" || it.id == "sw") {
              it.copy(active = true, tripped = false)
            } else it
          },
          wires,
          simulationEnabled = true,
        )
        val motor = res.components.find { it.id == "motor3" }
        when {
          res.diagnostics.shortCircuitDetected -> LabVerificationResult(
            false, 20, "Korsleting antar fasa! Pastikan R, S, dan T tidak terhubung satu sama lain."
          )
          motor?.motorDirection == MotorDirection.FORWARD -> LabVerificationResult(
            true, 100, "Sempurna! Motor 3 Fasa berputar Maju (CW) dengan urutan fasa R-S-T."
          )
          motor?.motorDirection == MotorDirection.REVERSE -> LabVerificationResult(
            true, 95, "Motor 3 Fasa berputar Mundur (CCW). Tukar 2 fasa jika ingin putaran Maju (CW)."
          )
          motor?.motorDirection == MotorDirection.PHASE_FAULT -> LabVerificationResult(
            false, 50, "Motor kekurangan fasa (Single Phasing)! Pastikan ketiga kabel U1, V1, W1 mendapat fasa berbeda."
          )
          else -> LabVerificationResult(
            false, 35, "Motor belum berputar. Pastikan MCB 3P, Saklar, dan koil A1-A2 Kontaktor tersambung benar."
          )
        }
      },
    ),

    TrainingLab(
      id = "lab_6_timer_otomatis",
      number = 6,
      title = "Otomasi Timer On-Delay",
      subtitle = "Menyalakan lampu otomatis setelah tunda waktu 2 detik",
      difficulty = "Lanjut",
      category = CircuitCategory.INDUSTRIAL,
      objective = "Rangkai Timer On-Delay (TDR): saat saklar aktif, Buzzer berbunyi selama 2 detik lalu otomatis berganti ke Lampu menyala.",
      wiringSteps = listOf(
        "Hubungkan L (PLN) -> IN (MCB) dan OUT (MCB) -> IN (Saklar).",
        "Hubungkan OUT (Saklar) ke koil 2+ (Timer) dan terminal COM 1 (Timer).",
        "Hubungkan N (PLN) ke 7- (Timer), X2 (Lampu), dan - (Buzzer).",
        "Hubungkan terminal NO (Timer) ke X1 (Lampu), dan NC (Timer) ke + (Buzzer).",
      ),
      initialComponents = listOf(
        CircuitComponent("pln", ComponentType.POWER_1P, "PLN 220V", 40f, 30f, active = true),
        CircuitComponent("mcb", ComponentType.MCB_1P, "MCB 10A", 40f, 165f, active = true),
        CircuitComponent("sw", ComponentType.SWITCH_SINGLE, "Saklar Mulai", 185f, 35f, active = true),
        CircuitComponent("timer", ComponentType.RELAY_TIMER, "Timer TDR 2s", 175f, 165f),
        CircuitComponent("lamp", ComponentType.LAMP_AC, "Lampu Utama", 40f, 320f),
        CircuitComponent("buzzer", ComponentType.BUZZER, "Buzzer Tunda", 195f, 325f),
      ),
      solutionWires = listOf(
        WireConnection("w1", "pln", "L", "mcb", "IN", WireColorType.PHASE_L1),
        WireConnection("w2", "mcb", "OUT", "sw", "IN", WireColorType.PHASE_L1),
        WireConnection("w3", "sw", "OUT", "timer", "2", WireColorType.CONTROL),
        WireConnection("w4", "sw", "OUT", "timer", "1", WireColorType.CONTROL),
        WireConnection("w5", "pln", "N", "timer", "7", WireColorType.NEUTRAL),
        WireConnection("w6", "timer", "3", "lamp", "X1", WireColorType.CONTROL),
        WireConnection("w7", "pln", "N", "lamp", "X2", WireColorType.NEUTRAL),
        WireConnection("w8", "timer", "4", "buzzer", "POS", WireColorType.CONTROL),
        WireConnection("w9", "pln", "N", "buzzer", "NEG", WireColorType.NEUTRAL),
      ),
      verify = { comps, wires ->
        val t0 = CircuitEngine.evaluate(
          comps.map {
            when (it.id) {
              "pln", "mcb", "sw" -> it.copy(active = true, tripped = false)
              "timer" -> it.copy(timerElapsedMs = 0L, timerReady = false)
              else -> it
            }
          },
          wires,
          simulationEnabled = true,
          deltaMs = 100L,
        )
        val tAfter = CircuitEngine.evaluate(
          t0.components,
          wires,
          simulationEnabled = true,
          deltaMs = 2100L,
        )
        val buzzBefore = t0.components.find { it.id == "buzzer" }?.energized == true
        val lampBefore = t0.components.find { it.id == "lamp" }?.energized == true
        val buzzAfter = tAfter.components.find { it.id == "buzzer" }?.energized == true
        val lampAfter = tAfter.components.find { it.id == "lamp" }?.energized == true
        when {
          t0.diagnostics.shortCircuitDetected -> LabVerificationResult(
            false, 20, "Korsleting terdeteksi! Periksa sambungan Timer."
          )
          buzzBefore && !lampBefore && !buzzAfter && lampAfter -> LabVerificationResult(
            true, 100, "Brilian! Timer menunda 2 detik via NC Buzzer lalu mengalihkan daya ke Lampu NO."
          )
          else -> LabVerificationResult(
            false, 45, "Timer belum beralih dari Buzzer (NC) ke Lampu (NO). Pastikan terminal 2+, 7-, COM, NO, dan NC benar."
          )
        }
      },
    ),
  )
}
