package com.charlotte.videomaker

import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.ConvolutionFunction1D
import androidx.media3.effect.SeparableConvolution
import kotlin.math.abs

@OptIn(UnstableApi::class)
class SharpnessEffect(private val amount: Float) : SeparableConvolution() {

    override fun getConvolution(
        presentationTimeUs: Long
    ): ConvolutionFunction1D {
        val strength = amount.coerceIn(0f, 1f) * 0.7f

        return object : ConvolutionFunction1D {
            override fun domainStart(): Float = -1f

            override fun domainEnd(): Float = 1f

            override fun value(samplePosition: Float): Float {
                val x = abs(samplePosition)
                return when {
                    x <= 0.5f -> (2f + strength) * (1f - 2f * x)
                    x <= 1f -> -strength * (2f - 2f * x)
                    else -> 0f
                }
            }
        }
    }
}
