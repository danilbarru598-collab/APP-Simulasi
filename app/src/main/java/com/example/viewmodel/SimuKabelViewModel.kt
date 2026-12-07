package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRepository
import com.example.data.LabVerificationResult
import com.example.data.SavedCircuitDoc
import com.example.data.SavedLabProgressDoc
import com.example.data.TrainingLab
import com.example.data.TrainingLabs
import com.example.model.CircuitCategory
import com.example.model.CircuitComponent
import com.example.model.CircuitDiagnostics
import com.example.model.ComponentType
import com.example.model.TerminalReading
import com.example.model.WireColorType
import com.example.model.WireConnection
import com.example.model.WorkbenchTool
import com.example.simulation.CircuitEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class CircuitSnapshot(
  val components: List<CircuitComponent>,
  val wires: List<WireConnection>,
)

data class WorkbenchUiState(
  val components: List<CircuitComponent> = emptyList(),
  val wires: List<WireConnection> = emptyList(),
  val diagnostics: CircuitDiagnostics = CircuitDiagnostics(),
  val simulationEnabled: Boolean = true,
  val activeTool: WorkbenchTool = WorkbenchTool.MOVE_INTERACT,
  val selectedWireColor: WireColorType = WireColorType.PHASE_L1,
  val pendingTerminal: Pair<String, String>? = null,
  val probedReading: TerminalReading? = null,
  val activeLab: TrainingLab? = null,
  val activeSavedCircuitId: String? = null,
  val activeCircuitTitle: String = "Contoh: Saklar Tunggal",
  val lastVerification: LabVerificationResult? = null,
  val snackbarMessage: String? = null,
  val isSaving: Boolean = false,
  val canUndo: Boolean = false,
)

class SimuKabelViewModel(
  private val repository: FirestoreRepository,
  val currentUserId: String,
) : ViewModel() {

  private val undoStack = ArrayDeque<CircuitSnapshot>()

  private val _workbench = MutableStateFlow(createInitialState())
  val workbench: StateFlow<WorkbenchUiState> = _workbench.asStateFlow()

  val savedCircuits: StateFlow<UiState<List<SavedCircuitDoc>>> =
    repository.observeCircuits(currentUserId)
      .map<List<SavedCircuitDoc>, UiState<List<SavedCircuitDoc>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing saved circuits", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat proyek tersimpan"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val labProgress: StateFlow<UiState<Map<String, SavedLabProgressDoc>>> =
    repository.observeLabProgress(currentUserId)
      .map<List<SavedLabProgressDoc>, UiState<Map<String, SavedLabProgressDoc>>> { list ->
        UiState.Success(list.associateBy { it.labId })
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing lab progress", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat progres lab"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  init {
    startSimulationTicker()
  }

  private fun createInitialState(): WorkbenchUiState {
    val firstLab = TrainingLabs.allLabs.first()
    val eval = CircuitEngine.evaluate(
      firstLab.initialComponents,
      firstLab.solutionWires,
      simulationEnabled = true,
    )
    return WorkbenchUiState(
      components = eval.components,
      wires = firstLab.solutionWires,
      diagnostics = eval.diagnostics,
      simulationEnabled = true,
      activeLab = firstLab,
      activeCircuitTitle = "Lab 1: ${firstLab.title}",
    )
  }

  private fun startSimulationTicker() {
    viewModelScope.launch {
      while (true) {
        delay(100L)
        val cur = _workbench.value
        if (cur.simulationEnabled && cur.components.any { it.type == ComponentType.RELAY_TIMER && it.energized && !it.timerReady }) {
          val eval = CircuitEngine.evaluate(
            cur.components,
            cur.wires,
            simulationEnabled = true,
            deltaMs = 100L,
          )
          _workbench.update {
            it.copy(components = eval.components, diagnostics = eval.diagnostics)
          }
        }
      }
    }
  }

  private fun pushUndo(state: WorkbenchUiState) {
    undoStack.addLast(CircuitSnapshot(state.components, state.wires))
    if (undoStack.size > 20) {
      undoStack.removeFirst()
    }
  }

  private fun reEvaluate(
    components: List<CircuitComponent>,
    wires: List<WireConnection>,
    simulationEnabled: Boolean,
  ): Pair<List<CircuitComponent>, CircuitDiagnostics> {
    val res = CircuitEngine.evaluate(components, wires, simulationEnabled)
    return res.components to res.diagnostics
  }

  fun toggleSimulation() {
    _workbench.update { cur ->
      val nextSim = !cur.simulationEnabled
      val resetComps = if (nextSim) {
        cur.components.map { it.copy(tripped = false) }
      } else {
        cur.components
      }
      val (comps, diag) = reEvaluate(resetComps, cur.wires, nextSim)
      cur.copy(
        simulationEnabled = nextSim,
        components = comps,
        diagnostics = diag,
        pendingTerminal = null,
        probedReading = null,
      )
    }
  }

  fun setTool(tool: WorkbenchTool) {
    _workbench.update {
      it.copy(
        activeTool = tool,
        pendingTerminal = null,
        probedReading = if (tool == WorkbenchTool.TEST_PEN) it.probedReading else null,
      )
    }
  }

  fun setWireColor(color: WireColorType) {
    _workbench.update {
      it.copy(
        selectedWireColor = color,
        activeTool = WorkbenchTool.WIRE,
      )
    }
  }

  fun addComponent(type: ComponentType) {
    _workbench.update { cur ->
      if (cur.components.size >= 50) {
        return@update cur.copy(snackbarMessage = "Maksimal 50 komponen per rangkaian.")
      }
      pushUndo(cur)
      val count = cur.components.count { it.type == type } + 1
      val defaultActive = when (type) {
        ComponentType.PUSH_NO, ComponentType.PUSH_NC -> false
        else -> true
      }
      val offset = (cur.components.size % 6) * 28f
      val newComp = CircuitComponent(
        id = "c_${UUID.randomUUID().toString().take(8)}",
        type = type,
        label = "${type.shortTag} $count",
        x = 60f + offset,
        y = 70f + (cur.components.size % 4) * 45f,
        active = defaultActive,
      )
      val nextComps = cur.components + newComp
      val (evalComps, diag) = reEvaluate(nextComps, cur.wires, cur.simulationEnabled)
      cur.copy(
        components = evalComps,
        diagnostics = diag,
        canUndo = undoStack.isNotEmpty(),
        snackbarMessage = "${type.title} ditambahkan",
      )
    }
  }

  fun moveComponent(componentId: String, deltaXDp: Float, deltaYDp: Float) {
    _workbench.update { cur ->
      val updated = cur.components.map { comp ->
        if (comp.id == componentId) {
          comp.copy(
            x = (comp.x + deltaXDp).coerceIn(8f, 920f),
            y = (comp.y + deltaYDp).coerceIn(8f, 920f),
          )
        } else {
          comp
        }
      }
      cur.copy(components = updated)
    }
  }

  fun onComponentTap(componentId: String) {
    val cur = _workbench.value
    if (cur.activeTool == WorkbenchTool.DELETE) {
      deleteComponent(componentId)
      return
    }
    // Interactive switching in Move/Interact or Simulation mode
    _workbench.update { state ->
      val updated = state.components.map { comp ->
        if (comp.id != componentId) comp
        else when (comp.type) {
          ComponentType.MCB_1P, ComponentType.MCB_3P -> {
            if (comp.tripped) comp.copy(tripped = false, active = true)
            else comp.copy(active = !comp.active)
          }
          ComponentType.THERMAL_OVERLOAD -> comp.copy(tripped = !comp.tripped)
          ComponentType.POWER_1P,
          ComponentType.POWER_3P,
          ComponentType.DC_PSU,
          ComponentType.SWITCH_SINGLE,
          ComponentType.SWITCH_TUKAR,
          ComponentType.PUSH_NO,
          ComponentType.PUSH_NC -> comp.copy(active = !comp.active)
          else -> comp
        }
      }
      val (evalComps, diag) = reEvaluate(updated, state.wires, state.simulationEnabled)
      state.copy(components = evalComps, diagnostics = diag)
    }
  }

  fun deleteComponent(componentId: String) {
    _workbench.update { cur ->
      pushUndo(cur)
      val nextComps = cur.components.filterNot { it.id == componentId }
      val nextWires = cur.wires.filterNot {
        it.fromComponentId == componentId || it.toComponentId == componentId
      }
      val (evalComps, diag) = reEvaluate(nextComps, nextWires, cur.simulationEnabled)
      cur.copy(
        components = evalComps,
        wires = nextWires,
        diagnostics = diag,
        pendingTerminal = null,
        canUndo = undoStack.isNotEmpty(),
      )
    }
  }

  fun onTerminalTap(componentId: String, terminalId: String) {
    val cur = _workbench.value
    when (cur.activeTool) {
      WorkbenchTool.TEST_PEN -> {
        val reading = cur.diagnostics.terminalReadings[componentId to terminalId]
          ?: TerminalReading(
            componentId,
            terminalId,
            com.example.model.PotentialType.FLOATING,
            false,
          )
        _workbench.update { it.copy(probedReading = reading) }
      }
      WorkbenchTool.WIRE, WorkbenchTool.MOVE_INTERACT -> {
        val pending = cur.pendingTerminal
        if (pending == null) {
          _workbench.update {
            it.copy(
              activeTool = WorkbenchTool.WIRE,
              pendingTerminal = componentId to terminalId,
            )
          }
        } else if (pending.first == componentId && pending.second == terminalId) {
          _workbench.update { it.copy(pendingTerminal = null) }
        } else {
          addWire(pending.first, pending.second, componentId, terminalId)
        }
      }
      WorkbenchTool.DELETE -> Unit
    }
  }

  private fun addWire(
    fromCompId: String,
    fromTermId: String,
    toCompId: String,
    toTermId: String,
  ) {
    _workbench.update { cur ->
      val duplicate = cur.wires.any {
        (it.fromComponentId == fromCompId && it.fromTerminalId == fromTermId &&
          it.toComponentId == toCompId && it.toTerminalId == toTermId) ||
          (it.fromComponentId == toCompId && it.fromTerminalId == toTermId &&
            it.toComponentId == fromCompId && it.toTerminalId == fromTermId)
      }
      if (duplicate) {
        return@update cur.copy(
          pendingTerminal = null,
          snackbarMessage = "Kabel pada terminal tersebut sudah terpasang.",
        )
      }
      if (cur.wires.size >= 150) {
        return@update cur.copy(
          pendingTerminal = null,
          snackbarMessage = "Maksimal 150 kabel per rangkaian.",
        )
      }
      pushUndo(cur)
      val newWire = WireConnection(
        id = "w_${UUID.randomUUID().toString().take(8)}",
        fromComponentId = fromCompId,
        fromTerminalId = fromTermId,
        toComponentId = toCompId,
        toTerminalId = toTermId,
        colorType = cur.selectedWireColor,
      )
      val nextWires = cur.wires + newWire
      val (evalComps, diag) = reEvaluate(cur.components, nextWires, cur.simulationEnabled)
      cur.copy(
        components = evalComps,
        wires = nextWires,
        diagnostics = diag,
        pendingTerminal = null,
        canUndo = undoStack.isNotEmpty(),
      )
    }
  }

  fun onWireTap(wireId: String) {
    val cur = _workbench.value
    if (cur.activeTool == WorkbenchTool.DELETE) {
      _workbench.update { state ->
        pushUndo(state)
        val nextWires = state.wires.filterNot { it.id == wireId }
        val (evalComps, diag) = reEvaluate(state.components, nextWires, state.simulationEnabled)
        state.copy(
          components = evalComps,
          wires = nextWires,
          diagnostics = diag,
          canUndo = undoStack.isNotEmpty(),
        )
      }
    } else if (cur.activeTool == WorkbenchTool.TEST_PEN) {
      val wire = cur.wires.find { it.id == wireId } ?: return
      val reading = cur.diagnostics.terminalReadings[wire.fromComponentId to wire.fromTerminalId]
        ?: cur.diagnostics.terminalReadings[wire.toComponentId to wire.toTerminalId]
      if (reading != null) {
        _workbench.update { it.copy(probedReading = reading) }
      }
    }
  }

  fun undo() {
    val snap = undoStack.removeLastOrNull() ?: return
    _workbench.update { cur ->
      val (evalComps, diag) = reEvaluate(snap.components, snap.wires, cur.simulationEnabled)
      cur.copy(
        components = evalComps,
        wires = snap.wires,
        diagnostics = diag,
        pendingTerminal = null,
        canUndo = undoStack.isNotEmpty(),
      )
    }
  }

  fun clearWires() {
    _workbench.update { cur ->
      if (cur.wires.isEmpty()) return@update cur
      pushUndo(cur)
      val (evalComps, diag) = reEvaluate(cur.components, emptyList(), cur.simulationEnabled)
      cur.copy(
        components = evalComps,
        wires = emptyList(),
        diagnostics = diag,
        pendingTerminal = null,
        canUndo = undoStack.isNotEmpty(),
        snackbarMessage = "Semua kabel dibersihkan",
      )
    }
  }

  fun createBlankSandbox() {
    undoStack.clear()
    _workbench.update {
      WorkbenchUiState(
        components = listOf(
          CircuitComponent("pln_1", ComponentType.POWER_1P, "PLN 220V", 50f, 35f, active = true),
          CircuitComponent("mcb_1", ComponentType.MCB_1P, "MCB 16A", 50f, 175f, active = true),
        ),
        wires = emptyList(),
        diagnostics = CircuitDiagnostics(),
        simulationEnabled = true,
        activeLab = null,
        activeSavedCircuitId = null,
        activeCircuitTitle = "Proyek Baru",
      )
    }
  }

  fun loadLab(lab: TrainingLab, withSolution: Boolean) {
    undoStack.clear()
    val wires = if (withSolution) lab.solutionWires else emptyList()
    val sim = withSolution
    val (evalComps, diag) = reEvaluate(lab.initialComponents, wires, sim)
    _workbench.update {
      WorkbenchUiState(
        components = evalComps,
        wires = wires,
        diagnostics = diag,
        simulationEnabled = sim,
        activeLab = lab,
        activeSavedCircuitId = null,
        activeCircuitTitle = "Lab ${lab.number}: ${lab.title}",
        activeTool = if (withSolution) WorkbenchTool.MOVE_INTERACT else WorkbenchTool.WIRE,
        snackbarMessage = if (withSolution) {
          "Contoh rangkaian Lab ${lab.number} dimuat"
        } else {
          "Tantangan Lab ${lab.number} dimulai! Hubungkan kabel sesuai panduan."
        },
      )
    }
  }

  fun verifyActiveLab() {
    val cur = _workbench.value
    val lab = cur.activeLab ?: return
    val result = lab.verify(cur.components, cur.wires)
    _workbench.update { it.copy(lastVerification = result) }

    viewModelScope.launch {
      repository.recordLabAttempt(lab.id, result.passed, result.score)
    }
  }

  fun dismissVerification() {
    _workbench.update { it.copy(lastVerification = null) }
  }

  fun saveCurrentCircuit(title: String, description: String, category: CircuitCategory) {
    val cur = _workbench.value
    _workbench.update { it.copy(isSaving = true) }
    viewModelScope.launch {
      val result = repository.saveCircuit(
        existingId = cur.activeSavedCircuitId,
        title = title,
        description = description,
        category = category,
        components = cur.components,
        wires = cur.wires,
      )
      result.fold(
        onSuccess = { savedId ->
          _workbench.update {
            it.copy(
              isSaving = false,
              activeSavedCircuitId = savedId,
              activeCircuitTitle = title.trim(),
              snackbarMessage = "Rangkaian '$title' tersimpan ke Cloud!",
            )
          }
        },
        onFailure = { err ->
          _workbench.update {
            it.copy(
              isSaving = false,
              snackbarMessage = "Gagal menyimpan: ${err.localizedMessage ?: "Kesalahan jaringan"}",
            )
          }
        },
      )
    }
  }

  fun loadSavedCircuit(doc: SavedCircuitDoc) {
    undoStack.clear()
    val comps = doc.components.map { it.toDomain() }
    val wires = doc.wires.map { it.toDomain() }
    val (evalComps, diag) = reEvaluate(comps, wires, simulationEnabled = true)
    _workbench.update {
      WorkbenchUiState(
        components = evalComps,
        wires = wires,
        diagnostics = diag,
        simulationEnabled = true,
        activeLab = null,
        activeSavedCircuitId = doc.id,
        activeCircuitTitle = doc.title,
        snackbarMessage = "Proyek '${doc.title}' dimuat",
      )
    }
  }

  fun deleteSavedCircuit(circuitId: String) {
    viewModelScope.launch {
      val res = repository.deleteCircuit(circuitId)
      res.fold(
        onSuccess = {
          _workbench.update {
            val clearedId = if (it.activeSavedCircuitId == circuitId) null else it.activeSavedCircuitId
            it.copy(activeSavedCircuitId = clearedId, snackbarMessage = "Proyek dihapus")
          }
        },
        onFailure = { err ->
          _workbench.update {
            it.copy(snackbarMessage = "Gagal menghapus: ${err.localizedMessage ?: "Error"}")
          }
        },
      )
    }
  }

  fun consumeSnackbar() {
    _workbench.update { it.copy(snackbarMessage = null) }
  }

  fun dismissTestPen() {
    _workbench.update { it.copy(probedReading = null) }
  }

  private companion object {
    const val TAG = "SimuKabelVM"
  }
}
