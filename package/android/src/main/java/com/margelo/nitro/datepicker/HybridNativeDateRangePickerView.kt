package com.margelo.nitro.datepicker

import android.content.res.Configuration
import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import androidx.core.util.Pair
import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.MaterialDatePicker
import com.margelo.nitro.core.Callback
import com.margelo.nitro.core.callOnUI
import com.margelo.nitro.renderer.AndroidHost
import com.margelo.nitro.renderer.NativeView
import com.margelo.nitro.renderer.ViewOperations
import com.margelo.nitro.renderer.ViewState
import java.util.Calendar
import java.util.Locale

/**
 * A button with the selected range that opens the Material 3 range dialog. Neither Android nor Material Components has
 * a range calendar that can be embedded in a view.
 */
class HybridNativeDateRangePickerView
private constructor(
  private val container: PickerContainer,
  override val nativeState: ViewState,
) : HybridNativeDateRangePickerViewSpec(), NativeView, ViewOperations by nativeState {
  private val pickedListeners = mutableListOf<Callback<(NativeDateRange) -> Unit>>()
  private val dismissListeners = mutableListOf<Callback<() -> Unit>>()
  private lateinit var button: Button

  // region Props

  override var startDate: Double? = null
    set(value) {
      if (field == value) return
      field = value
      updateText()
    }

  override var endDate: Double? = null
    set(value) {
      if (field == value) return
      field = value
      updateText()
    }

  // Read when the dialog opens.
  override var minimumDate: Double? = null
  override var maximumDate: Double? = null
  override var firstDayOfWeek: Double? = null
  override var title: String? = null
  override var positiveLabel: String? = null

  override var locale: String? = null
    set(value) {
      if (field == value) return
      field = value
      rebuild()
    }

  override var disabled: Boolean = false
    set(value) {
      field = value
      button.isEnabled = !value
    }

  // iOS only. The dialog takes its colors from the app theme.
  override var themeVariant: DatePickerThemeVariant? = null
  override var accentColor: Double? = null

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
    container.onAttached = { nativeState.invalidateLayout() }
    // The button reads the text size when it is created, so a new font scale needs a new one.
    container.onTextSizeChanged = {
      rebuild()
      // This happens outside a React update, so ask for the layout pass.
      nativeState.invalidateLayout()
    }
    rebuild()
  }

  // region Events

  override fun addOnRangePickedListener(listener: Callback<(NativeDateRange) -> Unit>): ListenerSubscription {
    pickedListeners.add(listener)
    return ListenerSubscription(
      Callback.native {
        pickedListeners.remove(listener)
        Unit
      }
    )
  }

  override fun addOnDismissListener(listener: Callback<() -> Unit>): ListenerSubscription {
    dismissListeners.add(listener)
    return ListenerSubscription(
      Callback.native {
        dismissListeners.remove(listener)
        Unit
      }
    )
  }

  private fun onRangePicked(start: Long, end: Long) {
    val range = NativeDateRange(localMidnight(start), localMidnight(end))
    startDate = range.startDate
    endDate = range.endDate
    for (listener in pickedListeners.toList()) listener.callOnUI(range)
  }

  // endregion

  private fun rebuild() {
    val base = AndroidHost.context
    val context = ContextThemeWrapper(base, base.theme)
    locale?.let { tag ->
      val configuration = Configuration()
      configuration.setLocale(Locale.forLanguageTag(tag))
      context.applyOverrideConfiguration(configuration)
    }
    container.removeAllViews()
    button =
      if (MaterialPickers.isSupported(base)) {
        MaterialButton(context, null, com.google.android.material.R.attr.materialButtonTonalStyle)
      } else {
        Button(context)
      }
    button.isEnabled = !disabled
    button.setOnClickListener { openDialog() }
    container.addView(button, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    updateText()
    nativeState.layoutNode.markDirty()
  }

  private fun updateText() {
    val start = startDate
    val end = endDate
    val text =
      if (start == null || end == null) {
        // "Start date – End date" in the button's language.
        button.context.getString(com.google.android.material.R.string.mtrl_picker_range_header_unselected)
      } else {
        val locale = locale?.let { Locale.forLanguageTag(it) } ?: Locale.getDefault()
        DateIntervalFormat.getInstance("yMMMd", locale).format(DateInterval(start.toLong(), end.toLong()))
      }
    if (button.text.toString() == text) return
    button.text = text
    // A user change happens outside a React update, so ask for layout.
    nativeState.invalidateLayout()
  }

  private fun openDialog() {
    // An accessibility service can click a disabled button.
    if (disabled || !MaterialPickers.isSupported(AndroidHost.activity)) return
    val minimum = minimumDate?.let(::utcDay)
    val maximum = maximumDate?.let(::utcDay)
    val start = startDate?.let(::utcDay)
    val end = endDate?.let(::utcDay)
    val builder = MaterialDatePicker.Builder.dateRangePicker()
    // The dialog throws for an end before the start.
    if (start != null && end != null && start <= end) builder.setSelection(Pair(start, end))
    builder.setCalendarConstraints(MaterialPickers.constraints(minimum, maximum, start, firstDayOfWeek))
    title?.let { builder.setTitleText(it) }
    positiveLabel?.let { builder.setPositiveButtonText(it) }
    val picker = builder.build()
    var isPicked = false
    picker.addOnPositiveButtonClickListener { range ->
      isPicked = true
      onRangePicked(range.first, range.second)
    }
    picker.addOnDismissListener {
      if (!isPicked) for (listener in dismissListeners.toList()) listener.callOnUI()
    }
    MaterialPickers.show(picker, testID)
  }

  private fun utcDay(millis: Double): Long =
    MaterialPickers.utcDay(Calendar.getInstance().apply { timeInMillis = millis.toLong() })

  private fun localMidnight(utcDay: Long): Double {
    val day = MaterialPickers.fromUtcDay(utcDay)
    return Calendar.getInstance().run {
      clear()
      set(day[Calendar.YEAR], day[Calendar.MONTH], day[Calendar.DAY_OF_MONTH])
      timeInMillis.toDouble()
    }
  }

  companion object : HybridNativeDateRangePickerViewSpec.Companion {
    override fun constructor(): HybridNativeDateRangePickerView {
      val container = PickerContainer(AndroidHost.context)
      container.orientation = LinearLayout.VERTICAL
      container.gravity = Gravity.CENTER_HORIZONTAL
      return HybridNativeDateRangePickerView(container, ViewState(container, HybridNativeDatePickerView.measure(container)))
    }
  }
}
