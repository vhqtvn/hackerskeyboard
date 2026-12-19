package vn.vhn.pckeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * The strip above the keys that offers a one-time code: tap the code to type it, the
 * cross to throw it away.
 */
class OtpStripView(context: Context) : LinearLayout(context) {
    var onUse: ((String) -> Unit)? = null
    var onDismiss: (() -> Unit)? = null

    private val chip = TextView(context)
    private val close = TextView(context)
    private var code: String? = null

    private fun dp(v: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(Color.BLACK)
        setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
        chip.apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(dp(14f), dp(6f), dp(14f), dp(6f))
            background = GradientDrawable().apply {
                cornerRadius = dp(16f).toFloat()
                setColor(0xFF2A2A2A.toInt())
                setStroke(dp(1f), 0xFFB8A060.toInt())
            }
            setOnClickListener { code?.let { onUse?.invoke(it) } }
        }
        close.apply {
            text = "✕"
            setTextColor(0xFF9A9A9A.toInt())
            textSize = 16f
            setPadding(dp(14f), dp(6f), dp(14f), dp(6f))
            setOnClickListener { onDismiss?.invoke() }
        }
        addView(chip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(close, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    fun bind(c: OtpCodes.Code) {
        code = c.value
        chip.text = context.getString(R.string.otp_chip, c.value, c.source)
        chip.typeface = Typeface.DEFAULT
    }
}
