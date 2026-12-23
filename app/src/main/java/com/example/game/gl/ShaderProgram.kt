package com.example.game.gl

import android.opengl.GLES20

class WorldShaderProgram {
    val programId: Int

    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uColor: Int
    val uUseTexture: Int
    val uTexture: Int
    val uUvScale: Int
    val uUvOffset: Int
    val uLightDir: Int
    val uAmbient: Int
    val uFogColor: Int
    val uFogStart: Int
    val uFogEnd: Int
    val uEmissive: Int

    val aPosition: Int
    val aNormal: Int
    val aUv: Int

    init {
        val vertexSrc = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform vec2 uUvScale;
            uniform vec2 uUvOffset;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying float vDist;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vUv = aUv * uUvScale + uUvOffset;
                vDist = length(worldPos.xyz);
            }
        """.trimIndent()

        val fragSrc = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uUseTexture;
            uniform sampler2D uTexture;
            uniform vec3 uLightDir;
            uniform float uAmbient;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uEmissive;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying float vDist;
            void main() {
                vec4 baseCol = uColor;
                if (uUseTexture > 0.5) {
                    vec4 texCol = texture2D(uTexture, vUv);
                    baseCol = vec4(texCol.rgb * uColor.rgb, texCol.a * uColor.a);
                }
                float diff = max(dot(normalize(vNormal), normalize(uLightDir)), 0.0);
                float hemi = normalize(vNormal).y * 0.18 + 0.18;
                float lit = clamp(uAmbient + diff * 0.62 + hemi + uEmissive, 0.0, 1.45);
                vec3 shaded = baseCol.rgb * lit;
                float fogFactor = clamp((vDist - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                vec3 finalRgb = mix(shaded, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, baseCol.a);
            }
        """.trimIndent()

        programId = linkProgram(vertexSrc, fragSrc)
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uTexture = GLES20.glGetUniformLocation(programId, "uTexture")
        uUvScale = GLES20.glGetUniformLocation(programId, "uUvScale")
        uUvOffset = GLES20.glGetUniformLocation(programId, "uUvOffset")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uAmbient = GLES20.glGetUniformLocation(programId, "uAmbient")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(programId, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(programId, "uFogEnd")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    companion object {
        fun compileShader(type: Int, src: String): Int {
            val id = GLES20.glCreateShader(type)
            GLES20.glShaderSource(id, src)
            GLES20.glCompileShader(id)
            return id
        }

        fun linkProgram(vSrc: String, fSrc: String): Int {
            val vs = compileShader(GLES20.GL_VERTEX_SHADER, vSrc)
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fSrc)
            val prog = GLES20.glCreateProgram()
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return prog
        }
    }
}

class SkyShaderProgram {
    val programId: Int
    val aPosition: Int
    val uTopColor: Int
    val uMidColor: Int
    val uHorizonColor: Int

    init {
        val vSrc = """
            attribute vec2 aPosition;
            varying float vY;
            void main() {
                vY = aPosition.y * 0.5 + 0.5;
                gl_Position = vec4(aPosition.xy, 0.9999, 1.0);
            }
        """.trimIndent()
        val fSrc = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uMidColor;
            uniform vec3 uHorizonColor;
            varying float vY;
            void main() {
                float t = clamp(vY, 0.0, 1.0);
                vec3 col = t < 0.52
                    ? mix(uHorizonColor, uMidColor, smoothstep(0.18, 0.52, t))
                    : mix(uMidColor, uTopColor, smoothstep(0.52, 0.95, t));
                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()
        programId = WorldShaderProgram.linkProgram(vSrc, fSrc)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uTopColor = GLES20.glGetUniformLocation(programId, "uTopColor")
        uMidColor = GLES20.glGetUniformLocation(programId, "uMidColor")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }
}
