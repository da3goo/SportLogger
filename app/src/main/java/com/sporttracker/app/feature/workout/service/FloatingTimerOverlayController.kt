package com.sporttracker.app.feature.workout.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.sporttracker.app.MainActivity
import com.sporttracker.app.R
import com.sporttracker.app.core.ui.components.formatClockTimer
import kotlin.math.abs

internal class FloatingTimerOverlayController(
    private val context: Context,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: View? = null
    private var timeTextView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    fun sync(
        state: RestTimerState,
        isAppInForeground: Boolean,
        floatingEnabled: Boolean,
    ) {
        val shouldShow = state.isRunning &&
            !isAppInForeground &&
            floatingEnabled &&
            Settings.canDrawOverlays(context)

        if (!shouldShow) {
            hide()
            return
        }

        if (overlayView == null) {
            show(state)
        } else {
            timeTextView?.text = formatClockTimer(state.remainingSeconds)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun show(state: RestTimerState) {
        if (overlayView != null) return

        val density = context.resources.displayMetrics.density
        val padH = (14 * density).toInt()
        val padV = (8 * density).toInt()
        val iconSize = (18 * density).toInt()
        val iconMargin = (6 * density).toInt()
        val cornerRadius = 24 * density
        val strokeWidth = (1.5f * density).toInt().coerceAtLeast(1)

        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setColor(COLOR_SURFACE)
            setStroke(strokeWidth, COLOR_ACCENT_GREEN)
        }

        val iconView = ImageView(context).apply {
            setImageResource(R.drawable.ic_timer_notification)
            setColorFilter(COLOR_ACCENT_GREEN)
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                marginEnd = iconMargin
            }
        }

        val textView = TextView(context).apply {
            text = formatClockTimer(state.remainingSeconds)
            setTextColor(COLOR_ACCENT_GREEN)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            this.background = background
            elevation = 8 * density
            addView(iconView)
            addView(textView)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (20 * density).toInt()
            y = (140 * density).toInt()
        }

        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                    }
                    params.x = initialX + dx
                    params.y = initialY + dy
                    if (overlayView != null) {
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        openMainActivity()
                    }
                    true
                }

                else -> false
            }
        }

        val added = runCatching {
            windowManager.addView(container, params)
            true
        }.getOrDefault(false)

        if (added) {
            overlayView = container
            timeTextView = textView
            layoutParams = params
        }
    }

    fun hide() {
        val view = overlayView ?: return
        runCatching { windowManager.removeView(view) }
        overlayView = null
        timeTextView = null
        layoutParams = null
    }

    private fun openMainActivity() {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(intent)
    }

    private companion object {
        val COLOR_SURFACE: Int = Color.parseColor("#E61C222B")
        val COLOR_ACCENT_GREEN: Int = Color.parseColor("#4ADE80")
    }
}
