package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "psychology_logs")
data class PsychologyLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val mood: Int, // 1 to 10
    val stress: Int, // 1 to 10
    val confidence: Int, // 1 to 10
    val fear: Int, // 1 to 10
    val greed: Int, // 1 to 10
    val discipline: Int, // 1 to 10
    val note: String = ""
)
