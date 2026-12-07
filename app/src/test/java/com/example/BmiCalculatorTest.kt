package com.example

import com.example.domain.BmiCalculator
import com.example.model.BmiCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BmiCalculatorTest {

    @Test
    fun adultHealthyRangeCalculatedAccurately() {
        val res = BmiCalculator.calculate(weightKg = 68.0, heightCm = 175.0, ageYears = 28)
        assertEquals(22.2, res.bmi, 0.1)
        assertEquals(BmiCategory.HEALTHY, res.category)
        assertFalse(res.isYouth)
    }

    @Test
    fun adultCategoriesMatchClinicalCutoffs() {
        assertEquals(BmiCategory.UNDERWEIGHT, BmiCalculator.calculate(48.0, 170.0, 25).category)
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.calculate(80.0, 170.0, 25).category)
        assertEquals(BmiCategory.OBESITY, BmiCalculator.calculate(95.0, 170.0, 25).category)
    }

    @Test
    fun youthUsesPercentileScreeningInsteadOfAdultCutoffs() {
        val res = BmiCalculator.calculate(weightKg = 62.0, heightCm = 165.0, ageYears = 15)
        assertEquals(BmiCategory.YOUTH_SCREENING, res.category)
        assertTrue(res.isYouth)
    }

    @Test
    fun imperialConversionsAreAccurate() {
        val kg = BmiCalculator.lbsToKg(154.324)
        assertEquals(70.0, kg, 0.2)
        val cm = BmiCalculator.feetInchesToCm(5, 9.0)
        assertEquals(175.26, cm, 0.1)
    }
}
