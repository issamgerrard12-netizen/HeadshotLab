package com.headshotlab.app.domain

import kotlin.math.roundToInt

enum class Playstyle(val dbKey: String) {
    RUSH("RUSH"),
    BALANCED("BALANCED"),
    SNIPER("SNIPER");

    companion object {
        fun fromKey(key: String): Playstyle =
            entries.firstOrNull { it.dbKey == key } ?: BALANCED
    }
}

data class SensitivityInput(
    val screenInches: Float = 6.5f,
    val dpi: Int = 411,
    val refreshRateHz: Int = 90,
    val ramGb: Int = 6,
    val playstyle: Playstyle = Playstyle.BALANCED,
    val fingerCount: Int = 3
)

/**
 * قيم حساسية ابتدائية مقترحة على مقياس ألعاب التصويب الحديثة (0 - 200)
 * ليقوم اللاعب بإدخالها يدوياً داخل إعدادات اللعبة وتجربتها.
 */
data class SensitivityRecommendation(
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniperScope: Int,
    val freeLook: Int,
    val fireButtonSize: Int // النسبة المئوية المقترحة لحجم زر الإطلاق (40% - 62%)
)

object SensitivityCalculator {

    fun calculate(input: SensitivityInput): SensitivityRecommendation {
        // 1. معامل حجم الشاشة: الشاشات الأكبر تحتاج حساسية أعلى قليلاً لتغطية نفس مسافة السحب
        val screenFactor = ((input.screenInches - 6.3f) * 6.5f).coerceIn(-10f, 12f)

        // 2. معامل الـ DPI: كلما زاد الـ DPI الفعلي للهاتف قلت الحاجة لرفع الحساسية لأقصى حد
        val dpiFactor = ((420 - input.dpi) / 22f).coerceIn(-18f, 16f)

        // 3. معامل معدل التحديث: الشاشات 90/120Hz توفر تتبعاً أنعم وتسمح بتحكم أدق عند حساسية متوسطة-عالية
        val refreshFactor = when {
            input.refreshRateHz >= 120 -> -4f
            input.refreshRateHz >= 90 -> 0f
            else -> 6f
        }

        // 4. معامل الرام: الأجهزة ذات الرام المنخفض تستفيد من حساسية أعلى قليلاً لتعويض هبوط الإطارات
        val ramFactor = when {
            input.ramGb <= 3 -> 10f
            input.ramGb <= 4 -> 5f
            input.ramGb <= 6 -> 0f
            else -> -3f
        }

        // 5. معامل عدد الأصابع: لاعبو 3 و4 أصابع لديهم تحكم أسرع بحركة الكاميرا
        val fingerGeneralOffset = when (input.fingerCount) {
            4 -> 6f
            3 -> 2f
            else -> -2f
        }

        // 6. القيم الأساسية حسب أسلوب اللعب
        val (baseGen, baseRed, base2x, base4x, baseSniper, baseFree, baseFireBtn) = when (input.playstyle) {
            Playstyle.RUSH -> BasePreset(178f, 166f, 152f, 138f, 88f, 145f, 47f)
            Playstyle.BALANCED -> BasePreset(162f, 152f, 140f, 126f, 96f, 132f, 51f)
            Playstyle.SNIPER -> BasePreset(148f, 136f, 124f, 114f, 118f, 122f, 54f)
        }

        val combinedOffset = screenFactor + dpiFactor + refreshFactor + ramFactor

        val general = (baseGen + combinedOffset + fingerGeneralOffset).roundToInt().coerceIn(85, 200)
        val redDot = (baseRed + combinedOffset * 0.90f).roundToInt().coerceIn(80, 200)
        val scope2x = (base2x + combinedOffset * 0.78f).roundToInt().coerceIn(70, 195)
        val scope4x = (base4x + combinedOffset * 0.70f).roundToInt().coerceIn(65, 190)
        val sniperScope = (baseSniper + combinedOffset * 0.45f).roundToInt().coerceIn(45, 165)
        val freeLook = (baseFree + combinedOffset * 0.65f + fingerGeneralOffset).roundToInt().coerceIn(60, 195)

        // حساب حجم زر الإطلاق (زر أصغر قليلاً يسهّل سرعة السحب للأعلى على الشاشات الكبيرة)
        val fireBtnScreenAdjust = ((6.4f - input.screenInches) * 3.5f)
        val fireBtnFingerAdjust = when (input.fingerCount) {
            4 -> -3f
            3 -> -1f
            else -> 2f
        }
        val fireButtonSize = (baseFireBtn + fireBtnScreenAdjust + fireBtnFingerAdjust)
            .roundToInt()
            .coerceIn(40, 62)

        return SensitivityRecommendation(
            general = general,
            redDot = redDot,
            scope2x = scope2x,
            scope4x = scope4x,
            sniperScope = sniperScope,
            freeLook = freeLook,
            fireButtonSize = fireButtonSize
        )
    }

    private data class BasePreset(
        val general: Float,
        val redDot: Float,
        val scope2x: Float,
        val scope4x: Float,
        val sniperScope: Float,
        val freeLook: Float,
        val fireBtn: Float
    )
}
