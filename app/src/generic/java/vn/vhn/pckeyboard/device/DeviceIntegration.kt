package vn.vhn.pckeyboard.device

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import androidx.core.app.NotificationManagerCompat
import vn.vhn.pckeyboard.LatinIME
import vn.vhn.pckeyboard.OtpListenerService
import vn.vhn.pckeyboard.R

/**
 * Seam between the shared keyboard code and whatever device-specific integration the
 * current product flavor ships. Each flavor provides its own object with this exact
 * fully-qualified name; shared code only ever sees this API, so nothing device-specific
 * (root, uinput injection, overlay windows, task listing) is compiled into other flavors.
 *
 * This is the `generic` implementation -- phones, foldables, tablets. No special
 * privileges, no second screen: the keyboard hooks are inert. The one extra is the
 * one-time code autofill, whose notification access is granted from the Main screen.
 */
object DeviceIntegration {
    /** True when a device-specific surface owns input and the main screen must stay bare. */
    val suppressMainScreenKeyboard: Boolean get() = false

    fun attachIme(ime: LatinIME) {}
    fun detachIme(ime: LatinIME) {}
    fun onEditorFocus(focused: Boolean) {}

    /** Lets a flavor add its own controls to the Main activity's extras container. */
    fun onMainActivityCreated(activity: Activity, extras: ViewGroup) {
        val button = Button(activity)
        fun refresh() {
            val granted = activity.packageName in
                NotificationManagerCompat.getEnabledListenerPackages(activity)
            button.setText(if (granted) R.string.otp_access_on else R.string.otp_access_off)
        }
        refresh()
        // Back from the settings screen re-focuses the window; read the state again then.
        button.viewTreeObserver.addOnWindowFocusChangeListener { if (it) refresh() }
        button.setOnClickListener {
            val component = ComponentName(activity, OtpListenerService::class.java)
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        component.flattenToString())
            } else {
                Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
            }
            try {
                activity.startActivity(intent)
            } catch (_: Exception) {
                activity.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }
        }
        extras.addView(button)
    }
}
