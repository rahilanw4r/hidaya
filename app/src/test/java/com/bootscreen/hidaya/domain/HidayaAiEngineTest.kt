package com.bootscreen.hidaya.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HidayaAiEngineTest {

    @Test
    fun `empty input returns friendly prompt`() {
        val reply = HidayaAiEngine.respond("   !!!")
        assertTrue(reply.isNoMatch)
        assertTrue(reply.body.contains("Fajr"))
    }

    @Test
    fun `greetings and thanks trigger intent before search`() {
        val greet = HidayaAiEngine.respond("Assalamu Alaikum")
        assertTrue(greet.isGreeting)
        assertEquals("Wa Alaikum Assalam", greet.title)

        val thanks = HidayaAiEngine.respond("JazakAllah")
        assertTrue(thanks.isGreeting)
    }

    @Test
    fun `comparison pair distinguishes fard and wajib`() {
        val reply = HidayaAiEngine.respond("difference between fard and wajib")
        assertFalse(reply.isNoMatch)
        assertEquals("Fard vs Wajib", reply.title)
        assertTrue(reply.body.contains("Wajib"))
    }

    @Test
    fun `follow up without context asks for clarification`() {
        val reply = HidayaAiEngine.respond("give example")
        assertTrue(reply.isNoMatch)
        assertEquals("Which topic do you mean?", reply.title)
    }

    @Test
    fun `follow up with context answers from previous topic`() {
        val first = HidayaAiEngine.respond("Fajr prayer")
        assertFalse(first.isNoMatch)
        val followUp = HidayaAiEngine.respond("source", context = first.updatedContext)
        assertFalse(followUp.isNoMatch)
        assertTrue(followUp.body.contains("Sahih Muslim"))
    }

    @Test
    fun `fuzzy typo and synonym expansion resolve properly`() {
        val typo = HidayaAiEngine.respond("tahajud")
        assertFalse(typo.isNoMatch)
        assertEquals("Tahajjud (Night Prayer)", typo.title)

        val synonym = HidayaAiEngine.respond("dua for stress")
        assertFalse(synonym.isNoMatch)
        assertEquals("Dua for Anxiety & Worry", synonym.title)
    }

    @Test
    fun `unrelated query respects strict relevance threshold`() {
        val reply = HidayaAiEngine.respond("quantum physics black hole equation")
        assertTrue(reply.isNoMatch)
        assertEquals("No exact match found", reply.title)
    }
}
