package app.linksheet.feature.backup.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

interface ExportModel {
}

@Serializable
@JsonIgnoreUnknownKeys
data class UnsupportedExportModel(val type: String?) : ExportModel
