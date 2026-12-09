package com.example.data

import kotlinx.coroutines.flow.Flow

interface ProjectStore {
    fun observeProjects(userId: String): Flow<List<ProjectDocument>>
    fun observeNotes(userId: String, projectId: String): Flow<List<SiteNoteDocument>>
    suspend fun createProject(userId: String, rawName: String, currency: String): Result<String>
    suspend fun renameProject(userId: String, projectId: String, rawName: String): Result<Unit>
    suspend fun deleteProject(userId: String, projectId: String): Result<Unit>
    suspend fun saveFullHouseMeasurements(
        userId: String,
        projectId: String,
        netArea: Double,
        unitPrice: Double,
        totalCost: Double,
        currency: String,
        deductionMode: DeductionMode,
        rooms: List<RoomMeasurement>,
        openings: List<OpeningDeduction>
    ): Result<Unit>
    suspend fun saveMaterialEstimate(
        userId: String,
        projectId: String,
        existingMaterials: Map<String, Map<String, Any?>>,
        estimate: MaterialEstimate
    ): Result<Unit>
    suspend fun saveSketchLines(
        userId: String,
        projectId: String,
        lines: List<SketchLine>
    ): Result<Unit>
    suspend fun addTextNote(
        userId: String,
        projectId: String,
        text: String
    ): Result<Unit>
    suspend fun addImageNote(
        userId: String,
        projectId: String,
        base64Jpeg: String,
        caption: String = ""
    ): Result<Unit>
    suspend fun deleteNote(userId: String, projectId: String, noteId: String): Result<Unit>
    suspend fun exportAllToJson(userId: String, projects: List<ProjectDocument>): Result<String>
    suspend fun importFromJson(userId: String, jsonText: String): Result<Int>
}
