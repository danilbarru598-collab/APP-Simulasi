package com.example.simulation

import com.example.model.CircuitComponent
import com.example.model.CircuitDiagnostics
import com.example.model.ComponentType
import com.example.model.MotorDirection
import com.example.model.PotentialType
import com.example.model.SimulationResult
import com.example.model.TerminalReading
import com.example.model.WireConnection
import com.example.model.terminals
import kotlin.math.roundToInt

/**
 * Deterministic nodal electrical & industrial control-logic solver.
 * Handles 1-phase/3-phase AC + 24V DC power, MCB short-circuit tripping,
 * switch/push-button contacts, magnetic contactors (with self-holding aux),
 * on-delay timers, thermal overload relays, and 1Φ/3Φ motor phase rotation.
 */
object CircuitEngine {

  private const val TIMER_DELAY_MS = 2000L

  fun evaluate(
    rawComponents: List<CircuitComponent>,
    wires: List<WireConnection>,
    simulationEnabled: Boolean,
    deltaMs: Long = 0L,
  ): SimulationResult {
    if (rawComponents.isEmpty()) {
      return SimulationResult(rawComponents, CircuitDiagnostics())
    }

    if (!simulationEnabled) {
      val reset = rawComponents.map { comp ->
        comp.copy(
          energized = false,
          timerElapsedMs = 0L,
          timerReady = false,
          motorDirection = MotorDirection.STOPPED,
          statusText = "",
        )
      }
      return SimulationResult(reset, CircuitDiagnostics())
    }

    var working = rawComponents.map { it }
    var shortDetected = false
    var shortMessage = ""
    var terminalPotentials: Map<Pair<String, String>, Set<PotentialType>> = emptyMap()

    // Iterative relaxation for cascaded contactors, self-holding latches, and timers
    for (pass in 0 until 6) {
      val uf = UnionFind()
      working.forEach { comp ->
        comp.type.terminals().forEach { term ->
          uf.add(comp.id to term.id)
        }
      }

      // 1. Connect external wires
      wires.forEach { wire ->
        val a = wire.fromComponentId to wire.fromTerminalId
        val b = wire.toComponentId to wire.toTerminalId
        if (uf.contains(a) && uf.contains(b)) {
          uf.union(a, b)
        }
      }

      // 2. Connect closed internal switch/relay contacts
      working.forEach { comp ->
        when (comp.type) {
          ComponentType.MCB_1P -> {
            if (comp.active && !comp.tripped) {
              uf.union(comp.id to "IN", comp.id to "OUT")
            }
          }
          ComponentType.MCB_3P -> {
            if (comp.active && !comp.tripped) {
              uf.union(comp.id to "L1_IN", comp.id to "L1_OUT")
              uf.union(comp.id to "L2_IN", comp.id to "L2_OUT")
              uf.union(comp.id to "L3_IN", comp.id to "L3_OUT")
            }
          }
          ComponentType.SWITCH_SINGLE -> {
            if (comp.active) {
              uf.union(comp.id to "IN", comp.id to "OUT")
            }
          }
          ComponentType.SWITCH_TUKAR -> {
            if (comp.active) {
              uf.union(comp.id to "COM", comp.id to "L1")
            } else {
              uf.union(comp.id to "COM", comp.id to "L2")
            }
          }
          ComponentType.PUSH_NO -> {
            if (comp.active) {
              uf.union(comp.id to "3", comp.id to "4")
            }
          }
          ComponentType.PUSH_NC -> {
            if (!comp.active) {
              uf.union(comp.id to "1", comp.id to "2")
            }
          }
          ComponentType.CONTACTOR -> {
            if (comp.energized) {
              uf.union(comp.id to "L1", comp.id to "T1")
              uf.union(comp.id to "L2", comp.id to "T2")
              uf.union(comp.id to "L3", comp.id to "T3")
              uf.union(comp.id to "13", comp.id to "14")
            }
          }
          ComponentType.RELAY_TIMER -> {
            if (comp.energized && comp.timerReady) {
              uf.union(comp.id to "1", comp.id to "3")
            } else {
              uf.union(comp.id to "1", comp.id to "4")
            }
          }
          ComponentType.THERMAL_OVERLOAD -> {
            if (!comp.tripped) {
              uf.union(comp.id to "95", comp.id to "96")
            } else {
              uf.union(comp.id to "97", comp.id to "98")
            }
          }
          else -> Unit
        }
      }

      // 3. Propagate source potentials across conductive nets
      val netSources = mutableMapOf<Pair<String, String>, MutableSet<PotentialType>>()
      fun injectSource(compId: String, termId: String, type: PotentialType) {
        val root = uf.find(compId to termId) ?: return
        netSources.getOrPut(root) { mutableSetOf() }.add(type)
      }

      working.forEach { comp ->
        if (comp.active) {
          when (comp.type) {
            ComponentType.POWER_1P -> {
              injectSource(comp.id, "L", PotentialType.L1)
              injectSource(comp.id, "N", PotentialType.N)
              injectSource(comp.id, "PE", PotentialType.PE)
            }
            ComponentType.POWER_3P -> {
              injectSource(comp.id, "R", PotentialType.L1)
              injectSource(comp.id, "S", PotentialType.L2)
              injectSource(comp.id, "T", PotentialType.L3)
              injectSource(comp.id, "N", PotentialType.N)
              injectSource(comp.id, "PE", PotentialType.PE)
            }
            ComponentType.DC_PSU -> {
              injectSource(comp.id, "POS", PotentialType.DC_POS)
              injectSource(comp.id, "NEG", PotentialType.DC_NEG)
            }
            else -> Unit
          }
        }
      }

      // Map every terminal to its net's potentials
      val potentialsMap = mutableMapOf<Pair<String, String>, Set<PotentialType>>()
      working.forEach { comp ->
        comp.type.terminals().forEach { term ->
          val key = comp.id to term.id
          val root = uf.find(key)
          potentialsMap[key] = root?.let { netSources[it]?.toSet() } ?: emptySet()
        }
      }
      terminalPotentials = potentialsMap

      // 4. Detect short circuits in any net
      val conflictingNets = netSources.filterValues { set -> isShortCircuit(set) }
      if (conflictingNets.isNotEmpty()) {
        shortDetected = true
        val sampleSet = conflictingNets.values.first()
        shortMessage = describeShort(sampleSet)

        // Trip any active MCB connected to or feeding a shorted net
        var trippedAny = false
        working = working.map { comp ->
          if ((comp.type == ComponentType.MCB_1P || comp.type == ComponentType.MCB_3P) &&
            comp.active && !comp.tripped
          ) {
            val touchesConflict = comp.type.terminals().any { t ->
              val root = uf.find(comp.id to t.id)
              root != null && conflictingNets.containsKey(root)
            }
            if (touchesConflict) {
              trippedAny = true
              comp.copy(tripped = true, active = false, statusText = "TRIP!")
            } else {
              comp
            }
          } else {
            comp
          }
        }
        if (trippedAny) {
          // Re-evaluate immediately with tripped MCB(s)
          shortDetected = true
          continue
        }
      }

      // 5. Evaluate coils, timers, lamps, motors, outlets, buzzers
      working = working.map { comp ->
        when (comp.type) {
          ComponentType.CONTACTOR -> {
            val pA1 = potentialsMap[comp.id to "A1"].orEmpty()
            val pA2 = potentialsMap[comp.id to "A2"].orEmpty()
            val hasDiff = hasValidAcOrDcDifference(pA1, pA2)
            comp.copy(
              energized = hasDiff,
              statusText = if (hasDiff) "AKTIF" else "STANDBY",
            )
          }
          ComponentType.RELAY_TIMER -> {
            val p2 = potentialsMap[comp.id to "2"].orEmpty()
            val p7 = potentialsMap[comp.id to "7"].orEmpty()
            val coilOn = hasValidAcOrDcDifference(p2, p7)
            if (!coilOn) {
              comp.copy(
                energized = false,
                timerElapsedMs = 0L,
                timerReady = false,
                statusText = "0.0s",
              )
            } else {
              val newElapsed = if (pass == 0) {
                (comp.timerElapsedMs + deltaMs).coerceAtMost(TIMER_DELAY_MS)
              } else {
                comp.timerElapsedMs
              }
              val ready = newElapsed >= TIMER_DELAY_MS
              val sec = ((TIMER_DELAY_MS - newElapsed) / 100.0).roundToInt() / 10.0
              comp.copy(
                energized = true,
                timerElapsedMs = newElapsed,
                timerReady = ready,
                statusText = if (ready) "ON" else "${sec}s",
              )
            }
          }
          ComponentType.LAMP_AC -> {
            val x1 = potentialsMap[comp.id to "X1"].orEmpty()
            val x2 = potentialsMap[comp.id to "X2"].orEmpty()
            val on = hasValidAcOrDcDifference(x1, x2)
            comp.copy(
              energized = on,
              statusText = if (on) "NYALA" else "MATI",
            )
          }
          ComponentType.STOP_KONTAK -> {
            val l = potentialsMap[comp.id to "L"].orEmpty()
            val n = potentialsMap[comp.id to "N"].orEmpty()
            val pe = potentialsMap[comp.id to "PE"].orEmpty()
            val on = hasValidAcDifference(l, n)
            val grounded = pe.contains(PotentialType.PE)
            comp.copy(
              energized = on,
              statusText = when {
                on && grounded -> "220V + PE"
                on -> "220V (NO PE)"
                else -> "0V"
              },
            )
          }
          ComponentType.MOTOR_1P -> {
            val u1 = potentialsMap[comp.id to "U1"].orEmpty()
            val u2 = potentialsMap[comp.id to "U2"].orEmpty()
            val on = hasValidAcDifference(u1, u2)
            comp.copy(
              energized = on,
              motorDirection = if (on) MotorDirection.FORWARD else MotorDirection.STOPPED,
              statusText = if (on) "1450 RPM" else "STOP",
            )
          }
          ComponentType.MOTOR_3P -> {
            val u1 = potentialsMap[comp.id to "U1"].orEmpty().firstPhaseOrNull()
            val v1 = potentialsMap[comp.id to "V1"].orEmpty().firstPhaseOrNull()
            val w1 = potentialsMap[comp.id to "W1"].orEmpty().firstPhaseOrNull()
            val phases = listOfNotNull(u1, v1, w1)
            when {
              phases.size == 3 && phases.toSet().size == 3 -> {
                val dir = detectThreePhaseDirection(u1!!, v1!!, w1!!)
                comp.copy(
                  energized = true,
                  motorDirection = dir,
                  statusText = if (dir == MotorDirection.FORWARD) "MAJU (CW)" else "MUNDUR (CCW)",
                )
              }
              phases.isNotEmpty() -> {
                comp.copy(
                  energized = false,
                  motorDirection = MotorDirection.PHASE_FAULT,
                  statusText = "FASA KURANG",
                )
              }
              else -> {
                comp.copy(
                  energized = false,
                  motorDirection = MotorDirection.STOPPED,
                  statusText = "STOP",
                )
              }
            }
          }
          ComponentType.BUZZER -> {
            val pos = potentialsMap[comp.id to "POS"].orEmpty()
            val neg = potentialsMap[comp.id to "NEG"].orEmpty()
            val on = hasValidAcOrDcDifference(pos, neg)
            comp.copy(
              energized = on,
              statusText = if (on) "BUNYI!" else "DIAM",
            )
          }
          else -> comp
        }
      }
    }

    // Build final diagnostics
    val terminalReadings = terminalPotentials.mapValues { (key, set) ->
      val p = when {
        isShortCircuit(set) -> PotentialType.SHORT
        set.contains(PotentialType.L1) -> PotentialType.L1
        set.contains(PotentialType.L2) -> PotentialType.L2
        set.contains(PotentialType.L3) -> PotentialType.L3
        set.contains(PotentialType.DC_POS) -> PotentialType.DC_POS
        set.contains(PotentialType.N) -> PotentialType.N
        set.contains(PotentialType.PE) -> PotentialType.PE
        set.contains(PotentialType.DC_NEG) -> PotentialType.DC_NEG
        else -> PotentialType.FLOATING
      }
      val isLive = p == PotentialType.L1 || p == PotentialType.L2 ||
        p == PotentialType.L3 || p == PotentialType.DC_POS
      TerminalReading(key.first, key.second, p, isLive)
    }

    val energizedWires = wires.filter { w ->
      val rFrom = terminalReadings[w.fromComponentId to w.fromTerminalId]
      val rTo = terminalReadings[w.toComponentId to w.toTerminalId]
      (rFrom?.isLive == true) || (rTo?.isLive == true)
    }.map { it.id }.toSet()

    var totalWatts = 0
    var activeLoads = 0
    working.forEach { comp ->
      if (comp.energized) {
        when (comp.type) {
          ComponentType.LAMP_AC -> { totalWatts += 20; activeLoads++ }
          ComponentType.MOTOR_1P -> { totalWatts += 520; activeLoads++ }
          ComponentType.MOTOR_3P -> { totalWatts += 1500; activeLoads++ }
          ComponentType.BUZZER -> { totalWatts += 10; activeLoads++ }
          ComponentType.CONTACTOR, ComponentType.RELAY_TIMER -> { totalWatts += 6 }
          ComponentType.STOP_KONTAK -> { activeLoads++ }
          else -> Unit
        }
      }
    }
    val totalAmps = if (totalWatts > 0) (totalWatts / 220.0) else 0.0

    return SimulationResult(
      components = working,
      diagnostics = CircuitDiagnostics(
        shortCircuitDetected = shortDetected,
        shortCircuitMessage = shortMessage,
        totalCurrentAmps = (totalAmps * 100.0).roundToInt() / 100.0,
        totalPowerWatts = totalWatts,
        activeLoadsCount = activeLoads,
        energizedWireIds = energizedWires,
        terminalReadings = terminalReadings,
      ),
    )
  }

  private fun isShortCircuit(set: Set<PotentialType>): Boolean {
    if (set.size <= 1) return false
    val acPhases = set.count { it == PotentialType.L1 || it == PotentialType.L2 || it == PotentialType.L3 }
    if (acPhases >= 2) return true
    if (acPhases >= 1 && (set.contains(PotentialType.N) || set.contains(PotentialType.PE))) return true
    if (set.contains(PotentialType.DC_POS) && set.contains(PotentialType.DC_NEG)) return true
    if ((set.contains(PotentialType.DC_POS) || set.contains(PotentialType.DC_NEG)) && acPhases >= 1) return true
    return false
  }

  private fun describeShort(set: Set<PotentialType>): String {
    val hasAcPhase = set.any { it == PotentialType.L1 || it == PotentialType.L2 || it == PotentialType.L3 }
    return when {
      set.count { it == PotentialType.L1 || it == PotentialType.L2 || it == PotentialType.L3 } >= 2 ->
        "Korsleting antar Fasa (380V)! Periksa sambungan R/S/T."
      hasAcPhase && set.contains(PotentialType.N) ->
        "Korsleting Fasa ke Netral (L-N)! MCB memutus arus."
      hasAcPhase && set.contains(PotentialType.PE) ->
        "Kebocoran Fasa ke Ground (L-PE)! Bahaya hubung singkat."
      set.contains(PotentialType.DC_POS) && set.contains(PotentialType.DC_NEG) ->
        "Korsleting DC (+24V ke 0V)!"
      else -> "Hubung singkat terdeteksi pada jalur!"
    }
  }

  private fun hasValidAcDifference(a: Set<PotentialType>, b: Set<PotentialType>): Boolean {
    if (a.isEmpty() || b.isEmpty() || isShortCircuit(a) || isShortCircuit(b)) return false
    val phasesA = a.filter { it == PotentialType.L1 || it == PotentialType.L2 || it == PotentialType.L3 }
    val phasesB = b.filter { it == PotentialType.L1 || it == PotentialType.L2 || it == PotentialType.L3 }
    if (phasesA.isNotEmpty() && b.contains(PotentialType.N)) return true
    if (phasesB.isNotEmpty() && a.contains(PotentialType.N)) return true
    if (phasesA.isNotEmpty() && phasesB.isNotEmpty() && phasesA.first() != phasesB.first()) return true
    return false
  }

  private fun hasValidAcOrDcDifference(a: Set<PotentialType>, b: Set<PotentialType>): Boolean {
    if (hasValidAcDifference(a, b)) return true
    if (isShortCircuit(a) || isShortCircuit(b)) return false
    if (a.contains(PotentialType.DC_POS) && b.contains(PotentialType.DC_NEG)) return true
    if (b.contains(PotentialType.DC_POS) && a.contains(PotentialType.DC_NEG)) return true
    return false
  }

  private fun Set<PotentialType>.firstPhaseOrNull(): PotentialType? =
    firstOrNull { it == PotentialType.L1 || it == PotentialType.L2 || it == PotentialType.L3 }

  private fun detectThreePhaseDirection(
    u: PotentialType,
    v: PotentialType,
    w: PotentialType,
  ): MotorDirection {
    val seq = Triple(u, v, w)
    return if (
      seq == Triple(PotentialType.L1, PotentialType.L2, PotentialType.L3) ||
      seq == Triple(PotentialType.L2, PotentialType.L3, PotentialType.L1) ||
      seq == Triple(PotentialType.L3, PotentialType.L1, PotentialType.L2)
    ) {
      MotorDirection.FORWARD
    } else {
      MotorDirection.REVERSE
    }
  }

  private class UnionFind {
    private val parent = mutableMapOf<Pair<String, String>, Pair<String, String>>()

    fun add(node: Pair<String, String>) {
      parent.putIfAbsent(node, node)
    }

    fun contains(node: Pair<String, String>): Boolean = parent.containsKey(node)

    fun find(node: Pair<String, String>): Pair<String, String>? {
      var cur = parent[node] ?: return null
      while (parent[cur] != cur) {
        cur = parent[cur]!!
      }
      var x = node
      while (parent[x] != cur) {
        val next = parent[x]!!
        parent[x] = cur
        x = next
      }
      return cur
    }

    fun union(a: Pair<String, String>, b: Pair<String, String>) {
      val ra = find(a) ?: return
      val rb = find(b) ?: return
      if (ra != rb) {
        parent[rb] = ra
      }
    }
  }
}
