package com.margelo.nitro.datepicker

import android.content.Context
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.fragment.app.DialogFragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.CompositeDateValidator
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.DateValidatorPointForward
import com.margelo.nitro.renderer.AndroidHost
import java.util.Calendar
import java.util.TimeZone

/**
 * Shared code for the pickers of Material Components. NitroUI's own runtime depends on that library, so using it here
 * adds nothing to an app.
 */
internal object MaterialPickers {
  private const val FRAGMENT_TAG = "nitro-ui-date-picker"
  private var hasWarned = false

  /** The Material pickers throw when the app theme does not inherit from a Material Components theme. */
  fun isSupported(context: Context): Boolean {
    val attribute = com.google.android.material.R.attr.materialCalendarStyle
    val isSupported = context.theme.resolveAttribute(attribute, TypedValue(), true)
    if (!isSupported && !hasWarned) {
      hasWarned = true
      Log.w("nitro-ui-date-picker", "The Material pickers need an app theme that inherits from a Material Components theme.")
    }
    return isSupported
  }

  /** Shows the dialog, unless one is already open or the app is in the background. */
  fun show(picker: DialogFragment, testID: String?): Boolean {
    val manager = AndroidHost.activity.supportFragmentManager
    if (manager.isStateSaved || manager.findFragmentByTag(FRAGMENT_TAG) != null) return false
    picker.showNow(manager, FRAGMENT_TAG)
    picker.view?.let { applyTestID(it, testID) }
    return true
  }

  /**
   * [minimum] and [maximum] are days from [utcDay]. Both are ignored when the minimum is after the maximum, which would
   * throw. [firstDayOfWeek] counts from 0 (Sunday), as in JavaScript.
   */
  fun constraints(minimum: Long?, maximum: Long?, selected: Long?, firstDayOfWeek: Double?): CalendarConstraints {
    if (minimum != null && maximum != null && minimum > maximum) return constraints(null, null, selected, firstDayOfWeek)
    val builder = CalendarConstraints.Builder()
    val validators = mutableListOf<CalendarConstraints.DateValidator>()
    minimum?.let {
      builder.setStart(it)
      validators.add(DateValidatorPointForward.from(it))
    }
    maximum?.let {
      builder.setEnd(it)
      validators.add(DateValidatorPointBackward.before(it))
    }
    builder.setValidator(CompositeDateValidator.allOf(validators))
    // The picker throws if it opens at a month outside the limits.
    val openAt = selected ?: utcDay(Calendar.getInstance())
    builder.setOpenAt(openAt.coerceAtMost(maximum ?: Long.MAX_VALUE).coerceAtLeast(minimum ?: Long.MIN_VALUE))
    firstDayOfWeek?.toInt()?.let { if (it in 0..6) builder.setFirstDayOfWeek(it + 1) }
    return builder.build()
  }

  /** The Material pickers use midnight in UTC for a day. Returns it for the day [calendar] shows in its time zone. */
  fun utcDay(calendar: Calendar): Long =
    utcCalendar().run {
      set(calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH])
      timeInMillis
    }

  /** The opposite of [utcDay]: a UTC calendar whose fields are the day's year, month and day. */
  fun fromUtcDay(day: Long): Calendar = utcCalendar().apply { timeInMillis = day }

  private fun utcCalendar(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear() }
}

/**
 * Lets UI Automator (Maestro, Appium) find the view by resource id. The view's tag is not an option: NitroUI keeps
 * its [com.margelo.nitro.renderer.ViewState] there.
 *
 * This replaces the view's accessibility delegate. Neither NitroUI 0.6 nor the framework sets one on these views; if
 * that changes, this must wrap the existing delegate instead.
 */
internal fun applyTestID(view: View, testID: String?) {
  view.accessibilityDelegate =
    if (testID == null) null
    else
      object : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
          super.onInitializeAccessibilityNodeInfo(host, info)
          info.viewIdResourceName = testID
        }
      }
}
