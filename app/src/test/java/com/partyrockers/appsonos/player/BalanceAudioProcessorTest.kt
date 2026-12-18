package com.partyrockers.appsonos.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceAudioProcessorTest {

    private fun process(balance: Int, samples: ShortArray): ShortArray {
        val processor = BalanceAudioProcessor()
        processor.balance = balance
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush()

        val input = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach(input::putShort)
        input.flip()
        processor.queueInput(input)

        val output = processor.output.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return ShortArray(output.remaining()) { output.get() }
    }

    @Test
    fun centerBalancePreservesStereoSamples() {
        val input = shortArrayOf(12_000, -8_000, 4_000, -2_000)
        assertEquals(input.toList(), process(0, input).toList())
    }

    @Test
    fun fullRightMutesLeftChannelOnly() {
        val input = shortArrayOf(10_000, 10_000, -10_000, -10_000)
        assertEquals(listOf<Short>(0, 10_000, 0, -10_000), process(100, input).toList())
    }

    @Test
    fun fullLeftMutesRightChannelOnly() {
        val input = shortArrayOf(10_000, 10_000, -10_000, -10_000)
        assertEquals(listOf<Short>(10_000, 0, -10_000, 0), process(-100, input).toList())
    }
}
