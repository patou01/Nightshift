package com.example.nightshift.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.View
import android.view.WindowManager

/**
 * Shared controller managing a full-screen non-touchable dimming overlay view via [WindowManager].
 *
 * Used by both [DimmerAccessibilityService] (using [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY],
 * which is a trusted overlay that does not trigger `FLAG_WINDOW_IS_OBSCURED`) and [ScreenDimmerService]
 * (as a [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY] fallback).
 */
class DimmerOverlayController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val windowType: Int,
    private val windowAlpha: Float? = null,
) {
    private var overlayView: View? = null
    private var isViewAdded = false
    private var currentOverlayColor: Int = 0
    private var colorAnimator: ValueAnimator? = null

    fun showOrUpdate(targetColor: Int, animationDurationMs: Long = 200L) {
        if (overlayView == null) {
            overlayView = View(context)
        }

        val params = WindowManager.LayoutParams().apply {
            type = windowType
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            format = PixelFormat.TRANSLUCENT
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT

            if (windowAlpha != null) {
                alpha = windowAlpha
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        if (!isViewAdded) {
            try {
                overlayView?.setBackgroundColor(0)
                currentOverlayColor = 0
                windowManager.addView(overlayView, params)
                isViewAdded = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            try {
                windowManager.updateViewLayout(overlayView, params)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        animateOverlayColor(targetColor, animationDurationMs)
    }

    fun remove(smooth: Boolean = true) {
        colorAnimator?.cancel()
        if (isViewAdded && overlayView != null) {
            if (smooth && currentOverlayColor != 0) {
                animateOverlayColor(0) {
                    removeInternal()
                }
            } else {
                removeInternal()
            }
        } else {
            removeInternal()
        }
    }

    fun destroy() {
        colorAnimator?.cancel()
        remove(smooth = false)
    }

    private fun animateOverlayColor(
        targetColor: Int,
        durationMs: Long = 300L,
        onEnd: (() -> Unit)? = null,
    ) {
        colorAnimator?.cancel()
        val startColor = currentOverlayColor
        if (startColor == targetColor || overlayView == null) {
            currentOverlayColor = targetColor
            overlayView?.setBackgroundColor(targetColor)
            onEnd?.invoke()
            return
        }

        val animator = ValueAnimator.ofObject(ArgbEvaluator(), startColor, targetColor).apply {
            duration = durationMs
            addUpdateListener { animation ->
                val animatedColor = animation.animatedValue as Int
                currentOverlayColor = animatedColor
                overlayView?.setBackgroundColor(animatedColor)
            }
            addListener(
                object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        currentOverlayColor = targetColor
                        onEnd?.invoke()
                    }
                },
            )
        }
        colorAnimator = animator
        animator.start()
    }

    private fun removeInternal() {
        if (isViewAdded && overlayView != null) {
            try {
                windowManager.removeView(overlayView)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isViewAdded = false
                overlayView = null
                currentOverlayColor = 0
            }
        }
    }
}
