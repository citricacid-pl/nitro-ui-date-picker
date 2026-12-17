import { useCallback, useLayoutEffect, useRef } from 'react'
import { processColor, registerView, viewPropsSetters, type ColorValue, type SharedViewProps } from 'nitro-ui-renderer'
import type { DatePickerThemeVariant } from './specs/DatePickerThemeVariant'
import { NativeDateRangePickerView } from './specs/NativeDateRangePickerView.nitro'

type HostProps = Omit<SharedViewProps, 'children'> & {
  startDate?: number
  endDate?: number
  minimumDate?: number
  maximumDate?: number
  locale?: string
  disabled?: boolean
  firstDayOfWeek?: number
  themeVariant?: DatePickerThemeVariant
  accentColor?: number
  title?: string
  positiveLabel?: string
  testID?: string
}

declare module 'nitro-ui-renderer' {
  interface ViewDefinitionMap {
    NitroDateRangePicker: { view: NativeDateRangePickerView; props: HostProps }
  }
}

const DateRangePickerHost = registerView('NitroDateRangePicker', () => new NativeDateRangePickerView(), {
  ...viewPropsSetters,
  startDate: (view, date) => { view.startDate = date },
  endDate: (view, date) => { view.endDate = date },
  minimumDate: (view, date) => { view.minimumDate = date },
  maximumDate: (view, date) => { view.maximumDate = date },
  locale: (view, locale) => { view.locale = locale },
  disabled: (view, disabled) => { view.disabled = disabled ?? false },
  firstDayOfWeek: (view, day) => { view.firstDayOfWeek = day },
  themeVariant: (view, variant) => { view.themeVariant = variant },
  accentColor: (view, color) => { view.accentColor = color },
  title: (view, title) => { view.title = title },
  positiveLabel: (view, label) => { view.positiveLabel = label },
  testID: (view, testID) => { view.testID = testID },
})

/** Two days, both included. Each is the start of its day in the device's time zone. */
export interface DateRange {
  startDate: Date
  endDate: Date
}

/** Props for {@link DateRangePicker}. Dates count as days in the device's time zone; their time is ignored. */
export interface DateRangePickerProps extends Omit<SharedViewProps, 'children'> {
  /** First day of the range. The picker is controlled: update both dates in `onChange`. */
  startDate?: Date | null
  /** Last day of the range. It can be the same day as `startDate`. */
  endDate?: Date | null
  /** Called when the user has picked both dates, not after the first one. */
  onChange?: (range: DateRange) => void
  /** Android only: called when the dialog closes without a new range. */
  onDismiss?: () => void
  /** The first day that can be picked. */
  minimumDate?: Date
  /** The last day that can be picked. */
  maximumDate?: Date
  /**
   * A BCP 47 identifier such as `pl-PL`. Defaults to the device locale. On Android it applies to the button; the
   * Material 3 dialog always uses the device locale.
   */
  locale?: string
  /** Blocks user interaction. Defaults to `false`. */
  disabled?: boolean
  /** The calendar's first column, from 0 (Sunday) to 6 (Saturday). Defaults to the locale's. */
  firstDayOfWeek?: 0 | 1 | 2 | 3 | 4 | 5 | 6
  /** iOS only: forces a light or dark calendar. On Android the app theme applies. */
  themeVariant?: DatePickerThemeVariant
  /** iOS only: tint of the arrows and today's date. UIKit has no color for the selected days. On Android the app theme's colors apply. */
  accentColor?: ColorValue
  /** Android only: title of the dialog. */
  title?: string
  /** Android only: label of the dialog's confirm button. */
  positiveButton?: { label?: string }
  /** Identifies the picker in UI tests: `accessibilityIdentifier` on iOS, the resource id on Android. */
  testID?: string
}

/** Picks a start and an end date: a calendar on iOS, a button that opens the Material 3 range dialog on Android. */
export function DateRangePicker(props: DateRangePickerProps) {
  const {
    startDate,
    endDate,
    onChange,
    onDismiss,
    minimumDate,
    maximumDate,
    accentColor,
    positiveButton,
    ...rest
  } = props
  const committedProps = useRef(props)

  useLayoutEffect(() => {
    committedProps.current = props
  })

  const attach = useCallback((view: NativeDateRangePickerView | null) => {
    if (view === null) {
      return
    }
    const picked = view.addOnRangePickedListener((range) => {
      committedProps.current.onChange?.({ startDate: new Date(range.startDate), endDate: new Date(range.endDate) })
    })
    const dismissed = view.addOnDismissListener(() => committedProps.current.onDismiss?.())
    return () => {
      picked.remove()
      dismissed.remove()
    }
  }, [])

  return (
    <DateRangePickerHost
      {...rest}
      ref={attach}
      startDate={startDate?.getTime()}
      endDate={endDate?.getTime()}
      minimumDate={minimumDate?.getTime()}
      maximumDate={maximumDate?.getTime()}
      accentColor={accentColor === undefined ? undefined : processColor(accentColor)}
      positiveLabel={positiveButton?.label}
    />
  )
}
