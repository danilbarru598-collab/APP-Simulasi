package com.example.data

import androidx.annotation.Keep
import com.example.model.CircuitCategory
import com.example.model.CircuitComponent
import com.example.model.ComponentType
import com.example.model.WireColorType
import com.example.model.WireConnection
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SavedComponentItem(
  val id: String = "",
  val type: String = ComponentType.LAMP_AC.name,
  val label: String = "",
  val x: Double = 0.0,
  val y: Double = 0.0,
  val active: Boolean = true,
) {
  fun toDomain(): CircuitComponent {
    val parsedType = enumValues<ComponentType>().firstOrNull { it.name == type } ?: ComponentType.LAMP_AC
    return CircuitComponent(
      id = id,
      type = parsedType,
      label = label.ifBlank { parsedType.shortTag },
      x = x.toFloat(),
      y = y.toFloat(),
      active = active,
    )
  }

  fun toMap(): Map<String, Any> = mapOf(
    "id" to id,
    "type" to type,
    "label" to label,
    "x" to x,
    "y" to y,
    "active" to active,
  )

  companion object {
    fun fromDomain(c: CircuitComponent): SavedComponentItem = SavedComponentItem(
      id = c.id,
      type = c.type.name,
      label = c.label,
      x = c.x.toDouble(),
      y = c.y.toDouble(),
      active = c.active,
    )
  }
}

@Keep
@IgnoreExtraProperties
data class SavedWireItem(
  val id: String = "",
  val fromComponentId: String = "",
  val fromTerminalId: String = "",
  val toComponentId: String = "",
  val toTerminalId: String = "",
  val colorType: String = WireColorType.PHASE_L1.name,
) {
  fun toDomain(): WireConnection {
    val parsedColor = enumValues<WireColorType>().firstOrNull { it.name == colorType }
      ?: WireColorType.PHASE_L1
    return WireConnection(
      id = id,
      fromComponentId = fromComponentId,
      fromTerminalId = fromTerminalId,
      toComponentId = toComponentId,
      toTerminalId = toTerminalId,
      colorType = parsedColor,
    )
  }

  fun toMap(): Map<String, Any> = mapOf(
    "id" to id,
    "fromComponentId" to fromComponentId,
    "fromTerminalId" to fromTerminalId,
    "toComponentId" to toComponentId,
    "toTerminalId" to toTerminalId,
    "colorType" to colorType,
  )

  companion object {
    fun fromDomain(w: WireConnection): SavedWireItem = SavedWireItem(
      id = w.id,
      fromComponentId = w.fromComponentId,
      fromTerminalId = w.fromTerminalId,
      toComponentId = w.toComponentId,
      toTerminalId = w.toTerminalId,
      colorType = w.colorType.name,
    )
  }
}

@Keep
@IgnoreExtraProperties
data class SavedCircuitDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = CircuitCategory.SANDBOX.name,
  val componentCount: Long = 0L,
  val wireCount: Long = 0L,
  val components: List<SavedComponentItem> = emptyList(),
  val wires: List<SavedWireItem> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun parsedCategory(): CircuitCategory =
    enumValues<CircuitCategory>().firstOrNull { it.name == category } ?: CircuitCategory.SANDBOX
}

@Keep
@IgnoreExtraProperties
data class SavedLabProgressDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val labId: String = "",
  val completed: Boolean = false,
  val score: Long = 0L,
  val attempts: Long = 1L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
