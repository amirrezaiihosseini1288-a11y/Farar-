package com.example.game.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.opengl.GLES20
import android.opengl.GLUtils

class GameTextures {
    val trackTex: Int = upload(createTrackBitmap())
    val buildingTex: Int = upload(createBuildingBitmap())
    val busTex: Int = upload(createBusBitmap())
    val trainTex: Int = upload(createTrainBitmap())
    val persianTileTex: Int = upload(createPersianTileBitmap())
    val hazardTex: Int = upload(createHazardBitmap())
    val coinTex: Int = upload(createCoinBitmap())
    val secretDeckTex: Int = upload(createSecretDeckBitmap())

    private fun upload(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return id
    }

    private fun createTrackBitmap(): Bitmap {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Concrete & deep slate ballast
        c.drawColor(Color.parseColor("#2A3553"))

        // Three distinct track beds
        val laneCenters = floatArrayOf(w * 0.21f, w * 0.50f, w * 0.79f)
        for (cx in laneCenters) {
            p.color = Color.parseColor("#354162")
            c.drawRect(cx - 64f, 0f, cx + 64f, h.toFloat(), p)

            // Wooden sleepers
            p.color = Color.parseColor("#5C4033")
            for (y in 0 until h step 64) {
                c.drawRoundRect(RectF(cx - 48f, y + 8f, cx + 48f, y + 26f), 4f, 4f, p)
            }

            // Gleaming steel rails
            p.color = Color.parseColor("#B8C7E8")
            c.drawRect(cx - 34f, 0f, cx - 26f, h.toFloat(), p)
            c.drawRect(cx + 26f, 0f, cx + 34f, h.toFloat(), p)
        }

        // Subtle lane divider glow strips
        p.color = Color.parseColor("#1CE6D3")
        p.alpha = 110
        c.drawRect(w * 0.355f - 3f, 0f, w * 0.355f + 3f, h.toFloat(), p)
        c.drawRect(w * 0.645f - 3f, 0f, w * 0.645f + 3f, h.toFloat(), p)

        // Side concrete curbing with gold & turquoise stripes
        p.alpha = 255
        p.color = Color.parseColor("#18213B")
        c.drawRect(0f, 0f, 34f, h.toFloat(), p)
        c.drawRect(w - 34f, 0f, w.toFloat(), h.toFloat(), p)
        p.color = Color.parseColor("#00E5D1")
        for (y in 0 until h step 128) {
            c.drawRect(24f, y.toFloat(), 32f, y + 64f, p)
            c.drawRect(w - 32f, y.toFloat(), w - 24f, y + 64f, p)
        }
        p.color = Color.parseColor("#FFC83D")
        for (y in 64 until h step 128) {
            c.drawRect(24f, y.toFloat(), 32f, y + 64f, p)
            c.drawRect(w - 32f, y.toFloat(), w - 24f, y + 64f, p)
        }
        return bmp
    }

    private fun createBuildingBitmap(): Bitmap {
        val w = 256; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#24325B"))

        // Subtle horizontal architectural bands
        p.color = Color.parseColor("#2F4174")
        for (y in 0 until h step 64) {
            c.drawRect(0f, y.toFloat(), w.toFloat(), y + 10f, p)
        }

        // Lit glowing windows (golden + turquoise + soft blue)
        var seed = 107
        for (row in 0 until 12) {
            for (col in 0 until 5) {
                seed = (seed * 1103515245 + 12345) and 0x7FFFFFFF
                val mod = seed % 10
                p.color = when {
                    mod < 4 -> Color.parseColor("#FFD275")
                    mod == 4 -> Color.parseColor("#54F0E3")
                    mod < 7 -> Color.parseColor("#6478AD")
                    else -> Color.parseColor("#1B2645")
                }
                val left = 18f + col * 46f
                val top = 16f + row * 41f
                c.drawRoundRect(RectF(left, top, left + 32f, top + 24f), 4f, 4f, p)
            }
        }
        return bmp
    }

    private fun createBusBitmap(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Base white tinted by uColor in shader
        c.drawColor(Color.WHITE)

        // Lower accent stripe
        p.color = Color.parseColor("#FFD54F")
        c.drawRect(0f, 178f, w.toFloat(), 210f, p)

        // Dark tinted passenger windows
        p.color = Color.parseColor("#14223D")
        for (i in 0 until 4) {
            val l = 16f + i * 58f
            c.drawRoundRect(RectF(l, 52f, l + 46f, 134f), 8f, 8f, p)
            // Glass reflection slash
            p.color = Color.parseColor("#4DA9E0")
            c.drawRect(l + 6f, 60f, l + 16f, 118f, p)
            p.color = Color.parseColor("#14223D")
        }
        return bmp
    }

    private fun createTrainBitmap(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.WHITE)

        // Racing orange stripe
        p.color = Color.parseColor("#FF7043")
        c.drawRect(0f, 152f, w.toFloat(), 184f, p)
        p.color = Color.parseColor("#00E5D1")
        c.drawRect(0f, 184f, w.toFloat(), 198f, p)

        // Sleek wide metro windows
        p.color = Color.parseColor("#10203F")
        for (i in 0 until 3) {
            val l = 18f + i * 78f
            c.drawRoundRect(RectF(l, 54f, l + 62f, 126f), 10f, 10f, p)
            p.color = Color.parseColor("#FFE082")
            c.drawRect(l + 6f, 62f, l + 56f, 116f, p)
            p.color = Color.parseColor("#10203F")
        }
        return bmp
    }

    private fun createPersianTileBitmap(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#0097A7"))

        // Geometric turquoise diamond mosaic
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        for (gy in 0 until 4) {
            for (gx in 0 until 4) {
                val cx = gx * 64f + 32f
                val cy = gy * 64f + 32f
                val path = Path().apply {
                    moveTo(cx, cy - 26f)
                    lineTo(cx + 26f, cy)
                    lineTo(cx, cy + 26f)
                    lineTo(cx - 26f, cy)
                    close()
                }
                p.color = Color.parseColor("#FFD54F")
                c.drawPath(path, p)
                p.style = Paint.Style.FILL
                p.color = Color.parseColor("#00E5D1")
                c.drawCircle(cx, cy, 10f, p)
                p.color = Color.parseColor("#0D234A")
                c.drawCircle(cx, cy, 4f, p)
                p.style = Paint.Style.STROKE
            }
        }
        return bmp
    }

    private fun createHazardBitmap(): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#1E2438"))
        p.color = Color.parseColor("#FF5252")
        for (x in -128 until 384 step 64) {
            val path = Path().apply {
                moveTo(x.toFloat(), h.toFloat())
                lineTo(x + 32f, h.toFloat())
                lineTo(x + 68f, 0f)
                lineTo(x + 36f, 0f)
                close()
            }
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun createCoinBitmap(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#FFC83D"))
        p.color = Color.parseColor("#FF9800")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        c.drawCircle(s / 2f, s / 2f, s * 0.40f, p)

        // Inner bright star emblem
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#FFF4B8")
        val star = Path()
        val cx = s / 2f; val cy = s / 2f
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) 30f else 13f
            val angle = Math.toRadians((i * 36 - 90).toDouble())
            val px = (cx + Math.cos(angle) * rad).toFloat()
            val py = (cy + Math.sin(angle) * rad).toFloat()
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        c.drawPath(star, p)
        return bmp
    }

    private fun createSecretDeckBitmap(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#1D2E5E"))
        p.color = Color.parseColor("#FFD54F")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 12f
        for (y in 0..256 step 64) {
            val chevron = Path().apply {
                moveTo(32f, y + 36f)
                lineTo(128f, y - 10f)
                lineTo(224f, y + 36f)
            }
            c.drawPath(chevron, p)
        }
        p.color = Color.parseColor("#00E5D1")
        p.style = Paint.Style.FILL
        c.drawRect(0f, 0f, 18f, h.toFloat(), p)
        c.drawRect(w - 18f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }
}
