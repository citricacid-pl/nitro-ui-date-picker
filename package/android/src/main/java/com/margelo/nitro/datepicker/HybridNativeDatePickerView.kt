package com.margelo.nitro.datepicker

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.DatePicker
import android.widget.LinearLayout
import android.widget.TimePicker
import com.margelo.nitro.core.Callback
import com.margelo.nitro.core.callOnUI
import com.margelo.nitro.renderer.AndroidHost
import com.margelo.nitro.renderer.LayoutNode
import com.margelo.nitro.renderer.NativeView
import com.margelo.nitro.renderer.ViewOperations
import com.margelo.nitro.renderer.ViewState
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale
import android.text.format.DateFormat as AndroidDateFormat

/**
 * Android date and time picker built from the framework widgets.
 *
 * - `inline` and `default`: `DatePicker` (calendar) and `TimePicker` (clock) embedded in the view.
 * - `spinner`: the same widgets in spinner mode. The framework exposes no public style for spinner mode, so the
 *   widgets are created with a Holo theme, whose picker styles use spinners.
 * - `compact`: buttons showing the date and time that open `DatePickerDialog` and `TimePickerDialog`.
 *
 * `datetime` shows the date part above the time part. The widgets are rebuilt when mode, display or locale change.
 *
 * NOT YET TESTED: the Android build needs NDK 29.0.14206865.
 */
class HybridNativeDatePickerView
private constructor(
  private val container: PickerContainer,
  override val nativeState: ViewState,
) : HybridNativeDatePickerViewSpec(), NativeView, ViewOperations by nativeState {
  private val listeners = mutableListOf<Callback<(Double) -> Unit>>()
  private val calendar: Calendar = Calendar.getInstance()
  private var datePicker: DatePicker? = null
  private var timePicker: TimePicker? = null
  private var dateButton: Button? = null
  private var timeButton: Button? = null

  /** Set while values are pushed into the widgets, so their change listeners do not emit events. */
  private var isApplying = false

  // region Props

  override var mode: DatePickerMode = DatePickerMode.DATE
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  override var display: DatePickerDisplay = DatePickerDisplay.DEFAULT
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  override var value: Double
    get() = calendar.timeInMillis.toDouble()
    set(value) {
      val millis = value.toLong()
      if (calendar.timeInMillis == millis) return
      // Programmatic changes do not emit change events.
      calendar.timeInMillis = millis
      syncWidgets()
    }

  override var minimumDate: Double? = null
    set(value) {
      field = value
      applyLimits()
    }

  override var maximumDate: Double? = null
    set(value) {
      field = value
      applyLimits()
    }

  override var locale: String? = null
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  /** Stored for API parity with iOS. The framework TimePicker has no public minute interval. */
  override var minuteInterval: Double = 1.0

  // endregion

  // Declared after the properties: Kotlin runs initializers in order, and rebuild() reads them.
  init {
    android.util.Log.w("DPDEBUG", "init")
    try {
    nativeState.bind(this)
    // The calendar can only be measured and laid out once it is in a window (see PickerContainer).
    container.onAttached = { nativeState.invalidateLayout() }
    rebuild()
    } catch (e: Throwable) { android.util.Log.e("DPDEBUG", "init failed", e); throw e }
    android.util.Log.w("DPDEBUG", "init done children=${container.childCount}")
  }

  // region Events

  override fun addOnValueChangedListener(listener: Callback<(Double) -> Unit>): ListenerSubscription {
    listeners.add(listener)
    val remove: Callback<() -> Unit> =
      Callback.native {
        listeners.remove(listener)
        Unit
      }
    return ListenerSubscription(remove)
  }

  private fun onDatePicked(year: Int, month: Int, day: Int) {
    if (isApplying) return
    calendar.set(year, month, day)
    commitUserChange()
  }

  private fun onTimePicked(hour: Int, minute: Int) {
    if (isApplying) return
    calendar.set(Calendar.HOUR_OF_DAY, hour)
    calendar.set(Calendar.MINUTE, minute)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    commitUserChange()
  }

  private fun commitUserChange() {
    // TimePicker has no limits of its own, so clamp here and show the clamped value.
    val millis = calendar.timeInMillis
    val clamped = millis.coerceIn(minimumDate?.toLong() ?: Long.MIN_VALUE, maximumDate?.toLong() ?: Long.MAX_VALUE)
    if (clamped != millis) calendar.timeInMillis = clamped
    syncWidgets()
    val value = clamped.toDouble()
    for (listener in listeners.toList()) listener.callOnUI(value)
  }

  // endregion

  // region Widgets

  private val showsDate: Boolean get() = mode != DatePickerMode.TIME
  private val showsTime: Boolean get() = mode != DatePickerMode.DATE

  private fun rebuild() {
    container.removeAllViews()
    datePicker = null
    timePicker = null
    dateButton = null
    timeButton = null

    val context = pickerContext(AndroidHost.context, spinner = display == DatePickerDisplay.SPINNER)
    if (display == DatePickerDisplay.COMPACT) {
      if (showsDate) {
        dateButton = Button(context).also { button ->
          button.setOnClickListener { openDateDialog() }
          container.addView(button, wrapContent())
        }
      }
      if (showsTime) {
        timeButton = Button(context).also { button ->
          button.setOnClickListener { openTimeDialog() }
          container.addView(button, wrapContent())
        }
      }
    } else {
      if (showsDate) {
        datePicker = DatePicker(context).also { picker ->
          if (display == DatePickerDisplay.SPINNER) {
            @Suppress("DEPRECATION")
            picker.calendarViewShown = false
          }
          picker.init(calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]) { _, year, month, day ->
            onDatePicked(year, month, day)
          }
          container.addView(picker, wrapContent())
        }
      }
      if (showsTime) {
        timePicker = TimePicker(context).also { picker ->
          picker.setIs24HourView(AndroidDateFormat.is24HourFormat(context))
          picker.setOnTimeChangedListener { _, hour, minute -> onTimePicked(hour, minute) }
          container.addView(picker, wrapContent())
        }
      }
    }
    applyLimits()
    syncWidgets()
    // Called from prop setters, where marking the node dirty is enough: layout runs at the end of the update.
    nativeState.layoutNode.markDirty()
  }

  private fun applyLimits() {
    val picker = datePicker ?: return
    // Reset first so that a new minimum above the old maximum (or the reverse) is accepted.
    picker.minDate = DEFAULT_MIN_DATE
    picker.maxDate = DEFAULT_MAX_DATE
    maximumDate?.let { picker.maxDate = it.toLong() }
    minimumDate?.let { picker.minDate = it.toLong() }
  }

  private fun syncWidgets() {
    isApplying = true
    try {
      datePicker?.updateDate(calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH])
      timePicker?.let { picker ->
        picker.hour = calendar[Calendar.HOUR_OF_DAY]
        picker.minute = calendar[Calendar.MINUTE]
      }
      val locale = resolvedLocale()
      var textChanged = false
      dateButton?.let { button ->
        val text = DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(calendar.time)
        if (button.text.toString() != text) {
          button.text = text
          textChanged = true
        }
      }
      timeButton?.let { button ->
        val text = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(calendar.time)
        if (button.text.toString() != text) {
          button.text = text
          textChanged = true
        }
      }
      // A user change happens outside a React update, so ask for layout when the buttons' size may change.
      if (textChanged) nativeState.invalidateLayout()
    } finally {
      isApplying = false
    }
  }

  private fun openDateDialog() {
    val context = pickerContext(AndroidHost.activity, spinner = false)
    val dialog =
      DatePickerDialog(
        context,
        { _, year, month, day -> onDatePicked(year, month, day) },
        calendar[Calendar.YEAR],
        calendar[Calendar.MONTH],
        calendar[Calendar.DAY_OF_MONTH],
      )
    maximumDate?.let { dialog.datePicker.maxDate = it.toLong() }
    minimumDate?.let { dialog.datePicker.minDate = it.toLong() }
    dialog.show()
  }

  private fun openTimeDialog() {
    val context = pickerContext(AndroidHost.activity, spinner = false)
    TimePickerDialog(
      context,
      { _, hour, minute -> onTimePicked(hour, minute) },
      calendar[Calendar.HOUR_OF_DAY],
      calendar[Calendar.MINUTE],
      AndroidDateFormat.is24HourFormat(context),
    ).show()
  }

  private fun resolvedLocale(): Locale = locale?.let { Locale.forLanguageTag(it) } ?: Locale.getDefault()

  /** A context with the requested locale and, for spinners, a theme whose picker styles use spinner mode. */
  private fun pickerContext(base: Context, spinner: Boolean): Context {
    val themed =
      if (spinner) ContextThemeWrapper(base, android.R.style.Theme_Holo_Light_NoActionBar)
      else ContextThemeWrapper(base, base.theme)
    locale?.let { tag ->
      val configuration = Configuration()
      configuration.setLocale(Locale.forLanguageTag(tag))
      themed.applyOverrideConfiguration(configuration)
    }
    return themed
  }

  private fun wrapContent() =
    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

  // endregion

  companion object : HybridNativeDatePickerViewSpec.Companion {
    /** The framework DatePicker's own defaults: 1 January 1900 and 31 December 2100. */
    private val DEFAULT_MIN_DATE = Calendar.getInstance().apply { set(1900, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
    private val DEFAULT_MAX_DATE = Calendar.getInstance().apply { set(2100, Calendar.DECEMBER, 31, 23, 59, 59) }.timeInMillis

    override fun constructor(): HybridNativeDatePickerView {
      val container = PickerContainer(AndroidHost.context)
      container.orientation = LinearLayout.VERTICAL
      container.gravity = Gravity.CENTER_HORIZONTAL
      return HybridNativeDatePickerView(container, ViewState(container, measure(container)))
    }

    /** Measures the widgets with Android's own measure pass, converted between points and pixels. */
    private fun measure(view: View): LayoutNode.Measure =
      LayoutNode.Measure { width, widthMode, height, heightMode ->
        try {
        val metrics = view.resources.displayMetrics
        val density = metrics.density
        view.measure(
          measureSpec(width, widthMode, density, metrics.widthPixels),
          measureSpec(height, heightMode, density, metrics.heightPixels),
        )
        android.util.Log.w("DPDEBUG", "measure in=$width/$widthMode x $height/$heightMode out=${view.measuredWidth / density} x ${view.measuredHeight / density}")
        LayoutNode.measuredSize(view.measuredWidth / density, view.measuredHeight / density)
        } catch (e: Throwable) { android.util.Log.e("DPDEBUG", "measure failed", e); throw e }
      }

    /**
     * An open dimension is measured AT_MOST the screen size, not UNSPECIFIED: the framework calendar reports an
     * effectively unbounded height when nothing limits it, which pushes the rest of the screen out of view.
     */
    private fun measureSpec(points: Float, mode: Int, density: Float, screenPixels: Int): Int {
      if (mode == LayoutNode.MEASURE_UNDEFINED) {
        return View.MeasureSpec.makeMeasureSpec(screenPixels, View.MeasureSpec.AT_MOST)
      }
      val pixels = kotlin.math.ceil(points * density).toInt().coerceAtLeast(0)
      val androidMode = if (mode == LayoutNode.MEASURE_EXACTLY) View.MeasureSpec.EXACTLY else View.MeasureSpec.AT_MOST
      return View.MeasureSpec.makeMeasureSpec(pixels, androidMode)
    }
  }
}

/**
 * Hosts the framework pickers.
 *
 * NitroUI lays views out before they are attached to a window. The framework calendar (`DayPickerView`) creates its
 * month pages only when attached, and its `onLayout` throws a NullPointerException without them. So children are not
 * laid out while detached, and attaching asks for a new layout pass, which also measures the calendar at full size.
 */
internal class PickerContainer(context: Context) : LinearLayout(context) {
  var onAttached: (() -> Unit)? = null

  override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
    if (!isAttachedToWindow) return
    super.onLayout(changed, l, t, r, b)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    onAttached?.invoke()
    requestLayout()
  }
}
