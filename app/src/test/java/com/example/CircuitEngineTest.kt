package com.example

import com.example.data.TrainingLabs
import com.example.model.CircuitComponent
import com.example.model.ComponentType
import com.example.model.WireColorType
import com.example.model.WireConnection
import com.example.simulation.CircuitEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitEngineTest {

  @Test
  fun allTrainingLabSolutionsPassVerification() {
    TrainingLabs.allLabs.forEach { lab ->
      val result = lab.verify(lab.initialComponents, lab.solutionWires)
      assertTrue(
        "Lab ${lab.id} failed verification: ${result.feedback}",
        result.passed,
      )
    }
  }

  @Test
  fun directShortCircuitTripsMcbAndReportsFault() {
    val comps = listOf(
      CircuitComponent("pln", ComponentType.POWER_1P, "PLN", 0f, 0f, active = true),
      CircuitComponent("mcb", ComponentType.MCB_1P, "MCB", 0f, 100f, active = true),
    )
    val wires = listOf(
      WireConnection("w1", "pln", "L", "mcb", "IN", WireColorType.PHASE_L1),
      WireConnection("w2", "mcb", "OUT", "pln", "N", WireColorType.NEUTRAL),
    )

    val eval = CircuitEngine.evaluate(comps, wires, simulationEnabled = true)
    assertTrue(eval.diagnostics.shortCircuitDetected)
    val mcb = eval.components.first { it.id == "mcb" }
    assertTrue(mcb.tripped)
    assertFalse(mcb.active)
  }
}
