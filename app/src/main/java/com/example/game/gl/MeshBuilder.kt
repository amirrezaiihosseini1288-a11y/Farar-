package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / STRIDE_FLOATS
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun draw(shader: WorldShaderProgram) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aUv)
        GLES20.glVertexAttribPointer(shader.aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    companion object {
        const val STRIDE_FLOATS = 8 // px, py, pz, nx, ny, nz, u, v
        const val STRIDE_BYTES = STRIDE_FLOATS * 4
    }
}

object MeshBuilder {

    private fun MutableList<Float>.vert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        add(x); add(y); add(z)
        add(nx); add(ny); add(nz)
        add(u); add(v)
    }

    private fun MutableList<Float>.quad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        u0: Float = 0f, v0: Float = 1f,
        u1: Float = 1f, v1: Float = 0f
    ) {
        vert(x0, y0, z0, nx, ny, nz, u0, v0)
        vert(x1, y1, z1, nx, ny, nz, u1, v0)
        vert(x2, y2, z2, nx, ny, nz, u1, v1)
        vert(x0, y0, z0, nx, ny, nz, u0, v0)
        vert(x2, y2, z2, nx, ny, nz, u1, v1)
        vert(x3, y3, z3, nx, ny, nz, u0, v1)
    }

    fun createUnitBox(): GlMesh {
        val h = 0.5f
        val d = ArrayList<Float>(36 * 8)
        // Front (+Z)
        d.quad(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
        // Back (-Z)
        d.quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        // Right (+X)
        d.quad(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
        // Left (-X)
        d.quad(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
        // Top (+Y)
        d.quad(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
        // Bottom (-Y)
        d.quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        return GlMesh(d.toFloatArray())
    }

    // Ramp sloping UP from +Z (y=0) toward -Z (y=1) so player running toward -Z climbs it!
    fun createRamp(): GlMesh {
        val h = 0.5f
        val d = ArrayList<Float>(24 * 8)
        // Sloped top
        val ny = 0.7071f
        val nz = 0.7071f
        d.quad(-h, 0f, h, h, 0f, h, h, 1f, -h, -h, 1f, -h, 0f, ny, nz)
        // Back vertical wall (-Z)
        d.quad(h, 0f, -h, -h, 0f, -h, -h, 1f, -h, h, 1f, -h, 0f, 0f, -1f)
        // Left triangle
        d.vert(-h, 0f, -h, -1f, 0f, 0f, 0f, 1f)
        d.vert(-h, 0f, h, -1f, 0f, 0f, 1f, 1f)
        d.vert(-h, 1f, -h, -1f, 0f, 0f, 0f, 0f)
        // Right triangle
        d.vert(h, 0f, h, 1f, 0f, 0f, 0f, 1f)
        d.vert(h, 0f, -h, 1f, 0f, 0f, 1f, 1f)
        d.vert(h, 1f, -h, 1f, 0f, 0f, 1f, 0f)
        return GlMesh(d.toFloatArray())
    }

    // Horizontal plane facing +Y (1x1 unit centered at origin)
    fun createGroundPlane(): GlMesh {
        val h = 0.5f
        val d = ArrayList<Float>(6 * 8)
        d.quad(-h, 0f, h, h, 0f, h, h, 0f, -h, -h, 0f, -h, 0f, 1f, 0f)
        return GlMesh(d.toFloatArray())
    }

    // Cylinder along Y axis (radius 0.5, height 1.0)
    fun createCylinder(segments: Int = 14): GlMesh {
        val d = ArrayList<Float>()
        val r = 0.5f
        val hy = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * r; val z0 = sin(a0) * r
            val x1 = cos(a1) * r; val z1 = sin(a1) * r
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            // Side
            d.vert(x0, -hy, z0, cos(a0), 0f, sin(a0), u0, 1f)
            d.vert(x1, -hy, z1, cos(a1), 0f, sin(a1), u1, 1f)
            d.vert(x1, hy, z1, cos(a1), 0f, sin(a1), u1, 0f)
            d.vert(x0, -hy, z0, cos(a0), 0f, sin(a0), u0, 1f)
            d.vert(x1, hy, z1, cos(a1), 0f, sin(a1), u1, 0f)
            d.vert(x0, hy, z0, cos(a0), 0f, sin(a0), u0, 0f)

            // Top cap
            d.vert(0f, hy, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            d.vert(x0, hy, z0, 0f, 1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
            d.vert(x1, hy, z1, 0f, 1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)

            // Bottom cap
            d.vert(0f, -hy, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            d.vert(x1, -hy, z1, 0f, -1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)
            d.vert(x0, -hy, z0, 0f, -1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
        }
        return GlMesh(d.toFloatArray())
    }

    // Coin facing Z axis (thin disc with metallic rim)
    fun createCoin(segments: Int = 16): GlMesh {
        val d = ArrayList<Float>()
        val r = 0.45f
        val hz = 0.08f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * r; val y0 = sin(a0) * r
            val x1 = cos(a1) * r; val y1 = sin(a1) * r

            // Front face (+Z)
            d.vert(0f, 0f, hz, 0f, 0f, 1f, 0.5f, 0.5f)
            d.vert(x0, y0, hz, 0f, 0f, 1f, 0.5f + cos(a0) * 0.48f, 0.5f - sin(a0) * 0.48f)
            d.vert(x1, y1, hz, 0f, 0f, 1f, 0.5f + cos(a1) * 0.48f, 0.5f - sin(a1) * 0.48f)

            // Back face (-Z)
            d.vert(0f, 0f, -hz, 0f, 0f, -1f, 0.5f, 0.5f)
            d.vert(x1, y1, -hz, 0f, 0f, -1f, 0.5f + cos(a1) * 0.48f, 0.5f - sin(a1) * 0.48f)
            d.vert(x0, y0, -hz, 0f, 0f, -1f, 0.5f + cos(a0) * 0.48f, 0.5f - sin(a0) * 0.48f)

            // Rim
            d.vert(x0, y0, -hz, cos(a0), sin(a0), 0f, 0f, 0f)
            d.vert(x0, y0, hz, cos(a0), sin(a0), 0f, 1f, 0f)
            d.vert(x1, y1, hz, cos(a1), sin(a1), 0f, 1f, 1f)
            d.vert(x0, y0, -hz, cos(a0), sin(a0), 0f, 0f, 0f)
            d.vert(x1, y1, hz, cos(a1), sin(a1), 0f, 1f, 1f)
            d.vert(x1, y1, -hz, cos(a1), sin(a1), 0f, 0f, 1f)
        }
        return GlMesh(d.toFloatArray())
    }

    // Low-poly UV sphere (radius 0.5) for shield bubble, heads, sun orb, particles
    fun createSphere(stacks: Int = 10, slices: Int = 14): GlMesh {
        val d = ArrayList<Float>()
        val r = 0.5f
        for (i in 0 until stacks) {
            val v0 = i.toFloat() / stacks
            val v1 = (i + 1).toFloat() / stacks
            val phi0 = (PI * v0 - PI / 2.0).toFloat()
            val phi1 = (PI * v1 - PI / 2.0).toFloat()
            for (j in 0 until slices) {
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices
                val th0 = (2.0 * PI * u0).toFloat()
                val th1 = (2.0 * PI * u1).toFloat()

                val nx00 = cos(phi0) * cos(th0); val ny00 = sin(phi0); val nz00 = cos(phi0) * sin(th0)
                val nx10 = cos(phi0) * cos(th1); val ny10 = sin(phi0); val nz10 = cos(phi0) * sin(th1)
                val nx11 = cos(phi1) * cos(th1); val ny11 = sin(phi1); val nz11 = cos(phi1) * sin(th1)
                val nx01 = cos(phi1) * cos(th0); val ny01 = sin(phi1); val nz01 = cos(phi1) * sin(th0)

                d.vert(nx00 * r, ny00 * r, nz00 * r, nx00, ny00, nz00, u0, v0)
                d.vert(nx10 * r, ny10 * r, nz10 * r, nx10, ny10, nz10, u1, v0)
                d.vert(nx11 * r, ny11 * r, nz11 * r, nx11, ny11, nz11, u1, v1)

                d.vert(nx00 * r, ny00 * r, nz00 * r, nx00, ny00, nz00, u0, v0)
                d.vert(nx11 * r, ny11 * r, nz11 * r, nx11, ny11, nz11, u1, v1)
                d.vert(nx01 * r, ny01 * r, nz01 * r, nx01, ny01, nz01, u0, v1)
            }
        }
        return GlMesh(d.toFloatArray())
    }
}
