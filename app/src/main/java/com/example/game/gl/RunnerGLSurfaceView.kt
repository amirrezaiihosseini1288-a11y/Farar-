package com.example.game.gl

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.game.GameWorldEngine
import com.example.game.SwipeAction
import kotlin.math.abs

class RunnerGLSurfaceView(
    context: Context,
    val renderer: RunnerGLRenderer,
    private val onSwipeDetected: (SwipeAction) -> Unit
) : GLSurfaceView(context) {

    private var downX = 0f
    private var downY = 0f
    private var swipeConsumed = false
    private val swipeThresholdPx = 38f * resources.displayMetrics.density

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                swipeConsumed = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!swipeConsumed) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                        swipeConsumed = true
                        val action = if (abs(dx) > abs(dy)) {
                            if (dx > 0f) SwipeAction.RIGHT else SwipeAction.LEFT
                        } else {
                            if (dy < 0f) SwipeAction.UP else SwipeAction.DOWN
                        }
                        onSwipeDetected(action)
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                swipeConsumed = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    fun dispatchToEngine(block: (GameWorldEngine) -> Unit) {
        queueEvent { block(renderer.engine) }
    }
}
