package com.margelo.nitro.datepicker

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.DatePicker
import android.widget.LinearLayout
import android.widget.NumberPicker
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
 * `datetime` shows the date part above the time part. The widgets are rebuilt when mode, display, locale, clock format
 * or theme change.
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

  /** The time spinner's minute wheel when it shows only multiples of [interval]. Its values are then step indexes. */
  private var steppedMinuteWheel: NumberPicker? = null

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

  override var minuteInterval: Double = 1.0
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  override var disabled: Boolean = false
    set(value) {
      field = value
      applyEnabled()
    }

  override var is24Hour: Boolean? = null
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  override var themeVariant: DatePickerThemeVariant? = null
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  /** iOS only. Android pickers take their accent color from the app theme. */
  override var accentColor: Double? = null

  // endregion

  // Declared after the properties: Kotlin runs initializers in order, and rebuild() reads them.
  init {
    nativeState.bind(this)
    // The calendar can only be measured and laid out once it is in a window (see PickerContainer).
    container.onAttached = { nativeState.invalidateLayout() }
    // The widgets read the text size when they are created, so a new font scale needs new widgets.
    container.onTextSizeChanged = {
      rebuild()
      // This happens outside a React update, so ask for the layout pass.
      nativeState.invalidateLayout()
    }
    rebuild()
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
    // The stepped spinner reports step indexes. Other pickers show every minute, so round to the nearest step.
    val stepped = if (steppedMinuteWheel != null) minute * interval else roundToStep(minute)
    calendar.set(Calendar.MINUTE, 0)
    calendar.add(Calendar.MINUTE, stepped)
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

  /** [minuteInterval] if it is valid (1–30 and a divisor of 60, as on iOS), otherwise 1. */
  private val interval: Int
    get() {
      val step = minuteInterval.toInt()
      return if (step in 1..30 && 60 % step == 0) step else 1
    }

  /** Rounds to the nearest step. 60 is possible and rolls over to the next hour when added to the calendar. */
  private fun roundToStep(minute: Int): Int = Math.round(minute.toFloat() / interval) * interval

  private fun uses24Hour(context: Context): Boolean = is24Hour ?: AndroidDateFormat.is24HourFormat(context)

  private fun rebuild() {
    container.removeAllViews()
    datePicker = null
    timePicker = null
    dateButton = null
    timeButton = null
    steppedMinuteWheel = null

    val context = pickerContext(AndroidHost.context, spinner = display == DatePickerDisplay.SPINNER)
    // Compact shows the date and time buttons side by side, the embedded pickers are stacked.
    container.orientation = if (display == DatePickerDisplay.COMPACT) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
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
          val params = wrapContent()
          if (showsDate) params.marginStart = (8 * context.resources.displayMetrics.density).toInt()
          container.addView(button, params)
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
          picker.setIs24HourView(uses24Hour(context))
          if (display == DatePickerDisplay.SPINNER && interval > 1) steppedMinuteWheel = stepMinuteWheel(picker)
          picker.setOnTimeChangedListener { _, hour, minute -> onTimePicked(hour, minute) }
          container.addView(picker, wrapContent())
        }
      }
    }
    applyLimits()
    applyEnabled()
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

  /**
   * Makes the spinner's minute wheel show only multiples of [interval]. The framework has no API for it, so this
   * finds the wheel by the platform's view id. Returns null if the wheel is not found; minutes are then rounded.
   */
  private fun stepMinuteWheel(picker: TimePicker): NumberPicker? {
    val id = picker.resources.getIdentifier("minute", "id", "android")
    val wheel = (if (id != 0) picker.findViewById<View>(id) else null) as? NumberPicker ?: return null
    val steps = 60 / interval
    wheel.displayedValues = null
    wheel.minValue = 0
    wheel.maxValue = steps - 1
    wheel.displayedValues = Array(steps) { String.format(resolvedLocale(), "%02d", it * interval) }
    wheel.wrapSelectorWheel = true
    return wheel
  }

  private fun applyEnabled() {
    val enabled = !disabled
    datePicker?.isEnabled = enabled
    timePicker?.isEnabled = enabled
    dateButton?.isEnabled = enabled
    timeButton?.isEnabled = enabled
  }

  private fun syncWidgets() {
    isApplying = true
    try {
      datePicker?.updateDate(calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH])
      timePicker?.let { picker ->
        picker.hour = calendar[Calendar.HOUR_OF_DAY]
        val minute = calendar[Calendar.MINUTE]
        picker.minute = if (steppedMinuteWheel != null) minute / interval else minute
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
        val text = timeFormat(locale).format(calendar.time)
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

  /** The locale's short time format, with the clock [is24Hour] asks for. */
  private fun timeFormat(locale: Locale): DateFormat {
    val clock = is24Hour ?: return DateFormat.getTimeInstance(DateFormat.SHORT, locale)
    return java.text.SimpleDateFormat(AndroidDateFormat.getBestDateTimePattern(locale, if (clock) "Hm" else "hm"), locale)
  }

  /**
   * A context for the platform dialogs, isolated from the app's AppCompat / Material Components setup: the app
   * theme's dialog overlays lack attributes the framework time picker needs (inflating it throws), and the activity's
   * layout inflater would swap the dialog buttons for Material buttons with unreadable colors.
   */
  private fun dialogContext(): Context {
    val activity = AndroidHost.activity
    val dark = isDark(activity)
    val themed =
      ContextThemeWrapper(
        FrameworkInflaterContext(activity),
        if (dark) android.R.style.Theme_DeviceDefault else android.R.style.Theme_DeviceDefault_Light,
      )
    locale?.let { tag ->
      val configuration = Configuration()
      configuration.setLocale(Locale.forLanguageTag(tag))
      themed.applyOverrideConfiguration(configuration)
    }
    return themed
  }

  private fun dialogTheme(context: Context): Int =
    if (isDark(context)) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert

  private fun isDark(context: Context): Boolean {
    val nightMode =
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    return themeVariant?.let { it == DatePickerThemeVariant.DARK } ?: nightMode
  }

  private fun openDateDialog() {
    // An accessibility service can click a disabled button.
    if (disabled) return
    val context = dialogContext()
    val dialog =
      DatePickerDialog(
        context,
        dialogTheme(context),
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
    // An accessibility service can click a disabled button.
    if (disabled) return
    val context = dialogContext()
    TimePickerDialog(
      context,
      dialogTheme(context),
      { _, hour, minute -> onTimePicked(hour, minute) },
      calendar[Calendar.HOUR_OF_DAY],
      calendar[Calendar.MINUTE],
      uses24Hour(context),
    ).show()
  }

  private fun resolvedLocale(): Locale = locale?.let { Locale.forLanguageTag(it) } ?: Locale.getDefault()

  /**
   * A context with the requested locale and theme. Spinners use a Holo theme, whose picker styles use spinner mode.
   * [themeVariant] picks the device default light or dark theme. Without it the app's theme applies, and spinners
   * follow the system's dark mode.
   */
  @Suppress("DEPRECATION")
  private fun pickerContext(base: Context, spinner: Boolean): Context {
    val dark = isDark(base)
    val themed =
      when {
        spinner -> ContextThemeWrapper(base, if (dark) android.R.style.Theme_Holo_NoActionBar else android.R.style.Theme_Holo_Light_NoActionBar)
        themeVariant == null -> ContextThemeWrapper(base, base.theme)
        else -> ContextThemeWrapper(base, if (dark) android.R.style.Theme_DeviceDefault else android.R.style.Theme_DeviceDefault_Light)
      }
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
        val metrics = view.resources.displayMetrics
        val density = metrics.density
        view.measure(
          measureSpec(width, widthMode, density, metrics.widthPixels),
          measureSpec(height, heightMode, density, metrics.heightPixels),
        )
        // Layout can round the frame down by a pixel, which wraps the text of a compact button. Ask for a spare one.
        val limit = if (widthMode == LayoutNode.MEASURE_UNDEFINED) Float.MAX_VALUE else width
        val measuredWidth = ((view.measuredWidth + 1) / density).coerceAtMost(limit)
        LayoutNode.measuredSize(measuredWidth, view.measuredHeight / density)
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
  var onTextSizeChanged: (() -> Unit)? = null
  private var fontScale = context.resources.configuration.fontScale

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    if (newConfig.fontScale == fontScale) return
    fontScale = newConfig.fontScale
    onTextSizeChanged?.invoke()
  }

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

/** Hands out a plain framework layout inflater instead of the activity's, which AppCompat has hooked. */
private class FrameworkInflaterContext(base: Context) : ContextWrapper(base) {
  private var inflater: LayoutInflater? = null

  override fun getSystemService(name: String): Any? {
    if (name != Context.LAYOUT_INFLATER_SERVICE) return super.getSystemService(name)
    return inflater ?: LayoutInflater.from(baseContext.applicationContext).cloneInContext(this).also { inflater = it }
  }
}
