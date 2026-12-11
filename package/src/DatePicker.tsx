import { useCallback, useLayoutEffect, useRef } from 'react'
import { registerView, viewPropsSetters, type SharedViewProps } from 'nitro-ui-renderer'
import type { DatePickerDisplay } from './specs/DatePickerDisplay'
import type { DatePickerMode } from './specs/DatePickerMode'
import { NativeDatePickerView } from './specs/NativeDatePickerView.nitro'

type HostProps = Omit<SharedViewProps, 'children'> & {
  mode?: DatePickerMode
  display?: DatePickerDisplay
  value: number
  minimumDate?: number
  maximumDate?: number
  locale?: string
  minuteInterval?: number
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
  /** Step of the minute wheel, 1–30 and a divisor of 60. Defaults to 1. */
  minuteInterval?: number
}

/** A native date and time picker. On Android it is a placeholder for now. */
export function DatePicker(props: DatePickerProps) {
  const { value, onChange, minimumDate, maximumDate, ...rest } = props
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
    />
  )
}
