package com.headshotlab.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * سجل جلسة تدريب محفوظ محلياً في قاعدة بيانات Room (SQLite).
 * Stores a completed training session offline for progress tracking.
 */
@Entity(tableName = "training_sessions")
data class TrainingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val dayKey: String,          // yyyy-MM-dd لتجميع الإحصائيات اليومية
    val mode: String,            // DRAG_SHOT | REFLEX_GRID | STRAFE_TRACKING
    val difficulty: String,      // EASY | MEDIUM | PRO
    val durationSec: Int,        // 30 | 60 | 0 (Free)
    val totalShots: Int,
    val headshots: Int,
    val bodyShots: Int,
    val misses: Int,
    val headshotRate: Float,     // 0f..100f
    val accuracyRate: Float,     // 0f..100f
    val avgReactionMs: Float,    // متوسط سرعة السحب أو رد الفعل بالمللي ثانية
    val avgDragAngleDeg: Float   // متوسط زاوية السحب بالدرجات (0..180)
)

/**
 * ملف إعدادات حساسية محفوظ محلياً مع ملاحظات المستخدم للمقارنة والتجربة.
 * Stores a user-saved sensitivity configuration profile offline.
 */
@Entity(tableName = "sensitivity_profiles")
data class SensitivityProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMillis: Long,
    val screenInches: Float,
    val dpi: Int,
    val refreshRateHz: Int,      // 60 | 90 | 120
    val ramGb: Int,              // 2 | 3 | 4 | 6 | 8 | 12
    val playstyle: String,       // RUSH | BALANCED | SNIPER
    val fingerCount: Int,        // 2 | 3 | 4
    val general: Int,            // 0..200
    val redDot: Int,             // 0..200
    val scope2x: Int,            // 0..200
    val scope4x: Int,            // 0..200
    val sniperScope: Int,        // 0..200
    val freeLook: Int,           // 0..200
    val fireButtonSize: Int,     // 35..75 (%)
    val notes: String
)
