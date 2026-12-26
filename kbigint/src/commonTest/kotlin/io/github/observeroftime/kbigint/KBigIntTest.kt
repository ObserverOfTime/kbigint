package io.github.observeroftime.kbigint

internal const val OVER_MAX_INT = 2147483648L
internal const val OVER_MAX_LONG = "9223372036854775808"

@Suppress("unused")
expect class KBigIntTest {
    fun testSign()

    fun testBits()

    fun testArithmetic()

    fun testIncDec()

    fun testNegate()

    fun testBitOps()

    fun testShifts()

    fun testNot()

    fun testModular()

    fun testGcdLcm()

    fun testPow()

    fun testRoot()

    fun testSqrt()

    fun testLog()

    fun testAbs()

    fun testCompare()

    fun testEquals()

    fun testHashCode()

    fun testToString()

    fun testByteArray()
}
