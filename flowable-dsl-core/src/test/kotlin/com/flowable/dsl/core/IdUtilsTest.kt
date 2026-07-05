package com.flowable.dsl.core

import kotlin.test.Test
import kotlin.test.assertEquals

class IdUtilsTest {

    @Test
    fun `single lowercase word is unchanged`() {
        assertEquals("hello", "hello".toElementId())
    }

    @Test
    fun `single uppercase word is lowercased`() {
        assertEquals("hello", "Hello".toElementId())
    }

    @Test
    fun `multi-word string becomes camelCase`() {
        assertEquals("helloWorld", "Hello World".toElementId())
    }

    @Test
    fun `three words become camelCase`() {
        assertEquals("myPlanModel", "My Plan Model".toElementId())
    }

    @Test
    fun `leading and trailing spaces are trimmed`() {
        assertEquals("helloWorld", "  Hello World  ".toElementId())
    }

    @Test
    fun `multiple internal spaces are collapsed`() {
        assertEquals("helloWorld", "Hello   World".toElementId())
    }

    @Test
    fun `already camelCase single token is fully lowercased`() {
        assertEquals("helloworld", "HelloWorld".toElementId())
    }

    @Test
    fun `word with numeric chars is preserved`() {
        assertEquals("task1", "Task1".toElementId())
    }

    @Test
    fun `multi-word with numbers becomes camelCase`() {
        assertEquals("task1Step2", "Task1 Step2".toElementId())
    }

    @Test
    fun `all lowercase multi-word`() {
        assertEquals("fooBar", "foo bar".toElementId())
    }
}
