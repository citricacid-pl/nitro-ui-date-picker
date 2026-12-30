package com.margelo.nitro.datepicker

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.DatePicker
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.ScrollView
import android.widget.TimePicker
import android.widget.ViewAnimator
import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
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
import java.util.SimpleTimeZone
import java.util.TimeZone
import android.text.format.DateFormat as AndroidDateFormat

/**
 * Android date and time picker built from the framework widgets.
 *
 * - `inline` and `default`: `DatePicker` (calendar) and `TimePicker` (clock) embedded in the view.
 * - `spinner`: the same widgets in spinner mode. The framework exposes no public style for spinner mode, so the
 *   widgets are created with a Holo theme, whose picker styles use spinners.
 * - `compact`: buttons showing the date and time that open `DatePickerDialog` and `TimePickerDialog`, or the Material 3
 *   dialogs when [design] asks for them.
 *
 * `datetime` shows the date part above the time part. The widgets are rebuilt when mode, display, locale, clock format
 * or theme change.
 */
class HybridNativeDatePickerView
private constructor(
  private val container: PickerContainer,
  override val nativeState: ViewState,
) : HybridNativeDatePickerViewSpec(), NativeView, ViewOperations by nativeState {
  private val listeners = mutableListOf<Callback<(NativeDatePickerEvent) -> Unit>>()
  private val calendar: Calendar = Calendar.getInstance()
  private var datePicker: DatePicker? = null
  private var timePicker: TimePicker? = null
  private var dateButton: Button? = null
  private var timeButton: Button? = null

  /** The time spinner's minute wheel when it shows only multiples of [interval]. Its values are then step indexes. */
  private var steppedMinuteWheel: NumberPicker? = null

  /** Set while values are pushed into the widgets, so their change listeners do not emit events. */
  private var isApplying = false

  /** Whether `compact` uses Material Components: [design] asks for it and the app theme supports it. */
  private var usesMaterial = false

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

  override var design: DatePickerDesign = DatePickerDesign.DEFAULT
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

  /** UIKit ignores both limits when the minimum is after the maximum. The Android pickers would throw. */
  private val hasValidLimits: Boolean
    get() = (minimumDate ?: Double.NEGATIVE_INFINITY) <= (maximumDate ?: Double.POSITIVE_INFINITY)

  private val lowerLimit: Double? get() = minimumDate.takeIf { hasValidLimits }
  private val upperLimit: Double? get() = maximumDate.takeIf { hasValidLimits }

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

  override var textColor: Double? = null
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  override var timeZoneName: String? = null
    set(value) {
      if (field == value) return
      field = value
      applyTimeZone()
    }

  override var timeZoneOffsetInMinutes: Double? = null
    set(value) {
      if (field == value) return
      field = value
      applyTimeZone()
    }

  override var firstDayOfWeek: Double? = null
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  // Read when a dialog opens.
  override var title: String? = null
  override var positiveButton: NativeDatePickerButton? = null
  override var negativeButton: NativeDatePickerButton? = null
  override var neutralButton: NativeDatePickerButton? = null

  override var testID: String? = null
    set(value) {
      if (field == value) return
      field = value
      applyTestID(container, value)
    }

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

  override fun addOnPickerEventListener(listener: Callback<(NativeDatePickerEvent) -> Unit>): ListenerSubscription {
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
    // The framework's calendar ignores isEnabled: its days still react to taps and accessibility clicks.
    if (disabled) {
      syncWidgets()
      return
    }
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
    val clamped = millis.coerceIn(lowerLimit?.toLong() ?: Long.MIN_VALUE, upperLimit?.toLong() ?: Long.MAX_VALUE)
    if (clamped != millis) calendar.timeInMillis = clamped
    syncWidgets()
    emit(DatePickerEventType.SET)
  }

  private fun emit(type: DatePickerEventType) {
    val utcOffset = calendar.timeZone.getOffset(calendar.timeInMillis) / 60_000.0
    val event = NativeDatePickerEvent(type, value, utcOffset)
    for (listener in listeners.toList()) listener.callOnUI(event)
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

    if (mode == DatePickerMode.COUNTDOWN) {
      // An error thrown here would unmount the whole app, so the picker only stays empty.
      Log.e("nitro-ui-date-picker", "mode=\"countdown\" is iOS only. The picker shows nothing on Android.")
      nativeState.layoutNode.markDirty()
      return
    }
    usesMaterial =
      design == DatePickerDesign.MATERIAL && display == DatePickerDisplay.COMPACT && MaterialPickers.isSupported(AndroidHost.context)
    val context = pickerContext(AndroidHost.context, spinner = display == DatePickerDisplay.SPINNER)
    // Compact shows the date and time buttons side by side, the embedded pickers are stacked.
    container.orientation = if (display == DatePickerDisplay.COMPACT) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
    if (display == DatePickerDisplay.COMPACT) {
      if (showsDate) {
        dateButton = compactButton(context).also { button ->
          button.setOnClickListener { openDateDialog() }
          container.addView(button, wrapContent())
        }
      }
      if (showsTime) {
        timeButton = compactButton(context).also { button ->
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
          applyFirstDayOfWeek(picker)
          applyTextColor(picker)
          container.addView(picker, wrapContent())
        }
      }
      if (showsTime) {
        timePicker = TimePicker(context).also { picker ->
          picker.setIs24HourView(uses24Hour(context))
          if (display == DatePickerDisplay.SPINNER && interval > 1) steppedMinuteWheel = stepMinuteWheel(picker)
          applyTextColor(picker)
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

  private fun compactButton(context: Context): Button =
    if (usesMaterial) MaterialButton(context, null, com.google.android.material.R.attr.materialButtonTonalStyle) else Button(context)

  private fun applyLimits() {
    val picker = datePicker ?: return
    // Reset first so that a new minimum above the old maximum (or the reverse) is accepted.
    picker.minDate = DEFAULT_MIN_DATE
    picker.maxDate = DEFAULT_MAX_DATE
    upperLimit?.let { picker.maxDate = toDeviceTimeZone(it) }
    lowerLimit?.let { picker.minDate = toDeviceTimeZone(it) }
  }

  private fun applyTimeZone() {
    calendar.timeZone = resolvedTimeZone()
    applyLimits()
    syncWidgets()
  }

  private fun resolvedTimeZone(): TimeZone {
    timeZoneName?.let { name ->
      // getTimeZone returns GMT for names it does not know.
      val zone = TimeZone.getTimeZone(name)
      if (zone.id != "GMT" || name == "GMT") return zone
      Log.w("nitro-ui-date-picker", "Unknown time zone \"$name\". Using the device's.")
      return TimeZone.getDefault()
    }
    return timeZoneOffsetInMinutes?.let { SimpleTimeZone((it * 60_000).toInt(), "GMT") } ?: TimeZone.getDefault()
  }

  /**
   * The framework pickers read their limits in the device's time zone. Returns the moment that has the same date and
   * time there as [millis] has in the picker's time zone.
   */
  private fun toDeviceTimeZone(millis: Double): Long {
    val source = Calendar.getInstance(calendar.timeZone).apply { timeInMillis = millis.toLong() }
    if (source.timeZone == TimeZone.getDefault()) return source.timeInMillis
    return Calendar.getInstance().run {
      clear()
      set(
        source[Calendar.YEAR], source[Calendar.MONTH], source[Calendar.DAY_OF_MONTH],
        source[Calendar.HOUR_OF_DAY], source[Calendar.MINUTE], source[Calendar.SECOND],
      )
      timeInMillis
    }
  }

  /** JavaScript counts days from 0 (Sunday), [Calendar] from 1. */
  private fun applyFirstDayOfWeek(picker: DatePicker) {
    val day = firstDayOfWeek?.toInt() ?: return
    if (day in 0..6) picker.firstDayOfWeek = day + 1
  }

  /** Colors the wheels of a spinner. NumberPicker has no API for it before Android 10. */
  private fun applyTextColor(view: View) {
    val color = textColor ?: return
    if (display != DatePickerDisplay.SPINNER || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    if (view is NumberPicker) {
      view.textColor = argb(color)
    } else if (view is ViewGroup) {
      for (index in 0 until view.childCount) applyTextColor(view.getChildAt(index))
    }
  }

  /** Converts an unsigned 32-bit 0xRRGGBBAA number to Android's 0xAARRGGBB. */
  private fun argb(rgba: Double): Int {
    val value = rgba.toLong()
    return Color.argb((value and 0xFF).toInt(), (value shr 24 and 0xFF).toInt(), (value shr 16 and 0xFF).toInt(), (value shr 8 and 0xFF).toInt())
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
        val text = format(DateFormat.getDateInstance(DateFormat.MEDIUM, locale))
        if (button.text.toString() != text) {
          button.text = text
          textChanged = true
        }
      }
      timeButton?.let { button ->
        val text = format(timeFormat(locale))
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

  private fun format(format: DateFormat): String {
    format.timeZone = calendar.timeZone
    return format.format(calendar.time)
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
    if (usesMaterial) return openMaterialDateDialog()
    val context = dialogContext()
    var handled = false
    val dialog =
      DatePickerDialog(
        context,
        dialogTheme(context),
        { _, year, month, day ->
          handled = true
          onDatePicked(year, month, day)
        },
        calendar[Calendar.YEAR],
        calendar[Calendar.MONTH],
        calendar[Calendar.DAY_OF_MONTH],
      )
    upperLimit?.let { dialog.datePicker.maxDate = toDeviceTimeZone(it) }
    lowerLimit?.let { dialog.datePicker.minDate = toDeviceTimeZone(it) }
    applyFirstDayOfWeek(dialog.datePicker)
    applyTestID(dialog.datePicker, testID)
    // React Native's picker sets the tag here too, for Espresso and Detox.
    dialog.datePicker.tag = testID
    fillDialogWidth(dialog.datePicker)
    show(dialog, isHandled = { handled })
  }

  /**
   * In portrait the platform's calendar and its header are only as wide as the calendar asks for. In a wider dialog that
   * leaves a strip of background beside them, so stretch them. Other layouts (landscape, spinners) are left alone.
   */
  private fun fillDialogWidth(picker: DatePicker) {
    val content = picker.getChildAt(0) as? LinearLayout ?: return
    if (content.orientation != LinearLayout.VERTICAL) return
    val scrollView = (0 until content.childCount).firstNotNullOfOrNull { content.getChildAt(it) as? ScrollView } ?: return
    // Switches between the calendar and the list of years.
    val animator = scrollView.getChildAt(0) as? ViewAnimator ?: return
    for (view in listOfNotNull(content, scrollView, animator.getChildAt(0))) {
      val params = view.layoutParams ?: continue
      params.width = ViewGroup.LayoutParams.MATCH_PARENT
      view.layoutParams = params
    }
  }

  private fun openTimeDialog() {
    // An accessibility service can click a disabled button.
    if (disabled) return
    if (usesMaterial) return openMaterialTimeDialog()
    val context = dialogContext()
    var handled = false
    val dialog =
      TimePickerDialog(
        context,
        dialogTheme(context),
        { _, hour, minute ->
          handled = true
          onTimePicked(hour, minute)
        },
        calendar[Calendar.HOUR_OF_DAY],
        calendar[Calendar.MINUTE],
        uses24Hour(context),
      )
    show(dialog, isHandled = { handled })
  }

  private fun openMaterialDateDialog() {
    val selected = MaterialPickers.utcDay(calendar)
    val builder = MaterialDatePicker.Builder.datePicker().setSelection(selected)
    builder.setCalendarConstraints(
      MaterialPickers.constraints(lowerLimit?.let(::utcDay), upperLimit?.let(::utcDay), selected, firstDayOfWeek)
    )
    title?.let { builder.setTitleText(it) }
    positiveButton?.label?.let { builder.setPositiveButtonText(it) }
    negativeButton?.label?.let { builder.setNegativeButtonText(it) }
    val picker = builder.build()
    var handled = false
    picker.addOnPositiveButtonClickListener { utcDay ->
      handled = true
      val day = MaterialPickers.fromUtcDay(utcDay)
      onDatePicked(day[Calendar.YEAR], day[Calendar.MONTH], day[Calendar.DAY_OF_MONTH])
    }
    picker.addOnDismissListener { if (!handled) emit(DatePickerEventType.DISMISSED) }
    MaterialPickers.show(picker, testID)
  }

  /** The day of [millis] in the picker's time zone, as the Material pickers count days. */
  private fun utcDay(millis: Double): Long =
    MaterialPickers.utcDay(Calendar.getInstance(calendar.timeZone).apply { timeInMillis = millis.toLong() })

  private fun openMaterialTimeDialog() {
    val builder =
      MaterialTimePicker.Builder()
        .setTimeFormat(if (uses24Hour(AndroidHost.activity)) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
        .setHour(calendar[Calendar.HOUR_OF_DAY])
        .setMinute(calendar[Calendar.MINUTE])
    title?.let { builder.setTitleText(it) }
    positiveButton?.label?.let { builder.setPositiveButtonText(it) }
    negativeButton?.label?.let { builder.setNegativeButtonText(it) }
    val picker = builder.build()
    var handled = false
    picker.addOnPositiveButtonClickListener {
      handled = true
      onTimePicked(picker.hour, picker.minute)
    }
    picker.addOnDismissListener { if (!handled) emit(DatePickerEventType.DISMISSED) }
    MaterialPickers.show(picker, testID)
  }

  /** Applies the title and buttons, shows the dialog and emits its events. [isHandled] tells if a value was picked. */
  private fun <T> show(dialog: T, isHandled: () -> Boolean) where T : AlertDialog, T : DialogInterface.OnClickListener {
    title?.let { dialog.setTitle(it) }
    // The framework dialogs handle their own positive and negative buttons, so only the labels change.
    positiveButton?.label?.let { dialog.setButton(DialogInterface.BUTTON_POSITIVE, it, dialog) }
    negativeButton?.label?.let { dialog.setButton(DialogInterface.BUTTON_NEGATIVE, it, dialog) }
    var isNeutral = false
    neutralButton?.label?.let { label ->
      dialog.setButton(DialogInterface.BUTTON_NEUTRAL, label) { _, _ -> isNeutral = true }
    }
    dialog.setOnDismissListener {
      if (isNeutral) emit(DatePickerEventType.NEUTRALBUTTONPRESSED) else if (!isHandled()) emit(DatePickerEventType.DISMISSED)
    }
    dialog.show()
    // The buttons exist once the dialog is shown.
    applyButtonColor(dialog, DialogInterface.BUTTON_POSITIVE, positiveButton)
    applyButtonColor(dialog, DialogInterface.BUTTON_NEGATIVE, negativeButton)
    applyButtonColor(dialog, DialogInterface.BUTTON_NEUTRAL, neutralButton)
  }

  private fun applyButtonColor(dialog: AlertDialog, which: Int, button: NativeDatePickerButton?) {
    val color = button?.textColor ?: return
    dialog.getButton(which)?.setTextColor(argb(color))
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
        // The Material widgets need the app's theme.
        themeVariant == null || usesMaterial -> ContextThemeWrapper(base, base.theme)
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
    internal fun measure(view: View): LayoutNode.Measure =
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
