import { useCallback, useLayoutEffect, useRef } from 'react'
import { processColor, registerView, viewPropsSetters, type ColorValue, type SharedViewProps } from 'nitro-ui-renderer'
import type { DatePickerDisplay } from './specs/DatePickerDisplay'
import type { DatePickerMode } from './specs/DatePickerMode'
import type { DatePickerThemeVariant } from './specs/DatePickerThemeVariant'
import { NativeDatePickerView } from './specs/NativeDatePickerView.nitro'

type HostProps = Omit<SharedViewProps, 'children'> & {
  mode?: DatePickerMode
  display?: DatePickerDisplay
  value: number
  minimumDate?: number
  maximumDate?: number
  locale?: string
  minuteInterval?: number
  disabled?: boolean
  is24Hour?: boolean
  themeVariant?: DatePickerThemeVariant
  accentColor?: number
}

declare module 'nitro-ui-renderer' {
  interface ViewDefinitionMap {
    NitroDatePicker: { view: NativeDatePickerView; props: HostProps }
  }
}

const DatePickerHost = registerView('NitroDatePicker', () => new NativeDatePickerView(), {
  ...viewPropsSetters,
  mode: (view, mode) => { view.mode = mode ?? 'date' },
  display: (view, display) => { view.display = display ?? 'default' },
  value: (view, value) => { view.value = value },
  minimumDate: (view, date) => { view.minimumDate = date },
  maximumDate: (view, date) => { view.maximumDate = date },
  locale: (view, locale) => { view.locale = locale },
  minuteInterval: (view, interval) => { view.minuteInterval = interval ?? 1 },
  disabled: (view, disabled) => { view.disabled = disabled ?? false },
  is24Hour: (view, is24Hour) => { view.is24Hour = is24Hour },
  themeVariant: (view, variant) => { view.themeVariant = variant },
  accentColor: (view, color) => { view.accentColor = color },
})

/** Props for {@link DatePicker}, modeled on `@react-native-community/datetimepicker`. */
export interface DatePickerProps extends Omit<SharedViewProps, 'children'> {
  /** The selected date. The picker is controlled: update it in `onChange`. */
  value: Date
  /** Called when the user picks a new date. */
  onChange?: (date: Date) => void
  /** Defaults to `'date'`. */
  mode?: DatePickerMode
  /** Defaults to `'default'`, the platform's choice for the mode. */
  display?: DatePickerDisplay
  minimumDate?: Date
  maximumDate?: Date
  /** A BCP 47 identifier such as `pl-PL`. Defaults to the device locale. */
  locale?: string
  /**
   * Step of the minutes, 1–30 and a divisor of 60. Defaults to 1. On Android the spinner shows only these minutes,
   * and minutes picked on the clock are rounded to the nearest step.
   */
  minuteInterval?: number
  /** Blocks user interaction. Defaults to `false`. */
  disabled?: boolean
  /** Android only: 24-hour clock in the time picker. Defaults to the device setting. iOS follows the locale. */
  is24Hour?: boolean
  /** Forces a light or dark picker. Defaults to the app's appearance. */
  themeVariant?: DatePickerThemeVariant
  /** iOS only: tint of the selection and controls. On Android the app theme's accent color applies. */
  accentColor?: ColorValue
}

/** A native date and time picker. */
export function DatePicker(props: DatePickerProps) {
  const { value, onChange, minimumDate, maximumDate, accentColor, ...rest } = props
  const committedProps = useRef(props)

  useLayoutEffect(() => {
    committedProps.current = props
  })

  const attach = useCallback((view: NativeDatePickerView | null) => {
    if (view === null) {
      return
    }
    const subscription = view.addOnValueChangedListener((ms) => {
      committedProps.current.onChange?.(new Date(ms))
    })
    return () => subscription.remove()
  }, [])

  return (
    <DatePickerHost
      {...rest}
      ref={attach}
      value={value.getTime()}
      minimumDate={minimumDate?.getTime()}
      maximumDate={maximumDate?.getTime()}
      accentColor={accentColor === undefined ? undefined : processColor(accentColor)}
    />
  )
}
