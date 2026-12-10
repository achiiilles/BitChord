package com.music.bitchord.ui.player

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.music.bitchord.R
import java.io.IOException

@OptIn(UnstableApi::class)
internal class AlbumMotionBlurEffect : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        AlbumMotionBlurShaderProgram(context, useHdr)
}

@OptIn(UnstableApi::class)
private class AlbumMotionBlurShaderProgram(
    context: Context,
    useHdr: Boolean,
) : BaseGlShaderProgram(
    useHighPrecisionColorComponents = useHdr,
    texturePoolCapacity = 1,
) {
    private val glProgram: GlProgram

    init {
        glProgram = try {
            GlProgram(
                context,
                R.raw.album_motion_blur_vertex_es2,
                R.raw.album_motion_blur_fragment_es2,
            )
        } catch (error: IOException) {
            throw VideoFrameProcessingException(error)
        } catch (error: GlUtil.GlException) {
            throw VideoFrameProcessingException(error)
        }

        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE,
        )

        val identity = GlUtil.create4x4IdentityMatrix()
        glProgram.setFloatsUniform("uTransformationMatrix", identity)
        glProgram.setFloatsUniform("uTexTransformationMatrix", identity)
        glProgram.setFloatUniform("uBlurStartFromTop", 0.56f)
        glProgram.setFloatUniform("uBlurFullFromTop", 0.78f)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        val width = inputWidth.coerceAtLeast(1)
        val height = inputHeight.coerceAtLeast(1)
        val sampleSpacingPx = (minOf(width, height) * 0.05f).coerceAtLeast(1f)

        glProgram.setFloatsUniform(
            "uTexelStep",
            floatArrayOf(sampleSpacingPx / width, sampleSpacingPx / height),
        )
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform(
                "uTexSampler",
                inputTexId,
                0,
            )
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (error: GlUtil.GlException) {
            throw VideoFrameProcessingException(error, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (error: GlUtil.GlException) {
            throw VideoFrameProcessingException(error)
        }
    }
}
