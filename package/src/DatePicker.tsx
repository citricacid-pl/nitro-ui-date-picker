import { useCallback, useEffect, useLayoutEffect, useRef } from 'react'
import { Platform } from 'nitro-ui-core'
import { processColor, registerView, viewPropsSetters, type ColorValue, type SharedViewProps } from 'nitro-ui-renderer'
import type { DatePickerDesign } from './specs/DatePickerDesign'
import type { DatePickerDisplay } from './specs/DatePickerDisplay'
import type { DatePickerEventType } from './specs/DatePickerEventType'
import type { DatePickerMode } from './specs/DatePickerMode'
import type { DatePickerThemeVariant } from './specs/DatePickerThemeVariant'
import type { NativeDatePickerButton } from './specs/NativeDatePickerButton'
import type { NativeDatePickerEvent } from './specs/NativeDatePickerEvent'
import { NativeDatePickerView } from './specs/NativeDatePickerView.nitro'

type HostProps = Omit<SharedViewProps, 'children'> & {
  mode?: DatePickerMode
  display?: DatePickerDisplay
  design?: DatePickerDesign
  value: number
  minimumDate?: number
  maximumDate?: number
  locale?: string
  minuteInterval?: number
  disabled?: boolean
  is24Hour?: boolean
  themeVariant?: DatePickerThemeVariant
  accentColor?: number
  textColor?: number
  timeZoneName?: string
  timeZoneOffsetInMinutes?: number
  firstDayOfWeek?: number
  title?: string
  positiveButton?: NativeDatePickerButton
  negativeButton?: NativeDatePickerButton
  neutralButton?: NativeDatePickerButton
  testID?: string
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
  design: (view, design) => { view.design = design ?? 'default' },
  value: (view, value) => { view.value = value },
  minimumDate: (view, date) => { view.minimumDate = date },
  maximumDate: (view, date) => { view.maximumDate = date },
  locale: (view, locale) => { view.locale = locale },
  minuteInterval: (view, interval) => { view.minuteInterval = interval ?? 1 },
  disabled: (view, disabled) => { view.disabled = disabled ?? false },
  is24Hour: (view, is24Hour) => { view.is24Hour = is24Hour },
  themeVariant: (view, variant) => { view.themeVariant = variant },
  accentColor: (view, color) => { view.accentColor = color },
  textColor: (view, color) => { view.textColor = color },
  timeZoneName: (view, name) => { view.timeZoneName = name },
  timeZoneOffsetInMinutes: (view, offset) => { view.timeZoneOffsetInMinutes = offset },
  firstDayOfWeek: (view, day) => { view.firstDayOfWeek = day },
  title: (view, title) => { view.title = title },
  positiveButton: (view, button) => { view.positiveButton = button },
  negativeButton: (view, button) => { view.negativeButton = button },
  neutralButton: (view, button) => { view.neutralButton = button },
  testID: (view, testID) => { view.testID = testID },
})

/** The event of `onValueChange`. */
export interface DateTimePickerChangeEvent {
  nativeEvent: {
    /** The picked date in milliseconds since the Unix epoch. */
    timestamp: number
    /** Offset of the picker's time zone from UTC at that date, in minutes. */
    utcOffset: number
  }
}

/** The event of `onChange`. Check `type` to tell a picked date from a closed picker. */
export interface DateTimePickerEvent extends DateTimePickerChangeEvent {
  type: DatePickerEventType
}

/** A button of the Android `compact` dialogs. */
export interface DatePickerButton {
  label?: string
  textColor?: ColorValue
}

/** Props for {@link DatePicker}, modeled on `@react-native-community/datetimepicker`. */
export interface DatePickerProps extends Omit<SharedViewProps, 'children'> {
  /**
   * The selected date. The picker is controlled: update it in `onChange`. In `countdown` mode the hours and minutes of
   * this date are the duration.
   */
  value: Date
  /**
   * Called when the user picks a date (`event.type` is `'set'`), closes the `compact` picker (`'dismissed'`) or presses
   * the Android dialog's neutral button (`'neutralButtonPressed'`). For the last two, `date` is the current value.
   *
   * Prefer `onValueChange`, `onDismiss` and `onNeutralButtonPress`: React Native deprecates `onChange` in their favor.
   *
   * On iOS `'dismissed'` follows every closed popover, also after a date was picked. On Android it means that the
   * dialog was closed without picking. `onValueChange`, `onDismiss` and `onNeutralButtonPress` replace it for their events.
   */
  onChange?: (event: DateTimePickerEvent, date: Date) => void
  /** Called when the user picks a date. `onChange` then gets no `'set'` events. */
  onValueChange?: (event: DateTimePickerChangeEvent, date: Date) => void
  /** Called when the `compact` picker closes. `onChange` then gets no `'dismissed'` events. */
  onDismiss?: () => void
  /** Android only: called for {@link neutralButton}. `onChange` then gets no `'neutralButtonPressed'` events. */
  onNeutralButtonPress?: () => void
  /**
   * Defaults to `'date'`. `'countdown'` picks a duration of up to 23 hours and 59 minutes. It is iOS only, always shows
   * wheels and ignores `minimumDate` and `maximumDate`.
   */
  mode?: DatePickerMode
  /** Defaults to `'default'`, the platform's choice for the mode. */
  display?: DatePickerDisplay
  /**
   * Android only: `'material'` opens the Material 3 dialogs from the `compact` display, in the colors of the app's
   * theme. The theme must inherit from a Material Components theme, as in the NitroUI template. Defaults to
   * `'default'`, the platform dialogs.
   */
  design?: DatePickerDesign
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
  /** Text color of the `spinner` display. On Android it needs Android 10 or newer. */
  textColor?: ColorValue
  /**
   * The time zone the picker shows, as an IANA name such as `Europe/Warsaw`. Defaults to the device's, also for unknown
   * names. Can't be combined with {@link timeZoneOffsetInMinutes}.
   */
  timeZoneName?: string
  /** The time zone as a fixed offset from UTC. Prefer {@link timeZoneName}, which follows daylight saving time. */
  timeZoneOffsetInMinutes?: number
  /** Android only: the calendar's first column, from 0 (Sunday) to 6 (Saturday). Defaults to the locale's. */
  firstDayOfWeek?: 0 | 1 | 2 | 3 | 4 | 5 | 6
  /** Android only: title of the `compact` dialogs. */
  title?: string
  /** Android only: label and color of the `compact` dialogs' confirm button. */
  positiveButton?: DatePickerButton
  /** Android only: label and color of the `compact` dialogs' cancel button. */
  negativeButton?: DatePickerButton
  /** Android only: adds a third button to the `compact` dialogs. It needs a label. Not in the Material 3 dialogs. */
  neutralButton?: DatePickerButton
  /** Identifies the picker in UI tests: `accessibilityIdentifier` on iOS, the resource id on Android. */
  testID?: string
}

function optionalColor(color: ColorValue | undefined): number | undefined {
  return color === undefined ? undefined : processColor(color)
}

function nativeButton(button: DatePickerButton | undefined): NativeDatePickerButton | undefined {
  return button && { label: button.label, textColor: optionalColor(button.textColor) }
}

function emit(props: DatePickerProps, { type, timestamp, utcOffset }: NativeDatePickerEvent) {
  const nativeEvent = { timestamp, utcOffset }
  // As in React Native, a specific callback replaces `onChange` for its event.
  if (type === 'set' && props.onValueChange) {
    props.onValueChange({ nativeEvent }, new Date(timestamp))
  } else if (type === 'dismissed' && props.onDismiss) {
    props.onDismiss()
  } else if (type === 'neutralButtonPressed' && props.onNeutralButtonPress) {
    props.onNeutralButtonPress()
  } else {
    props.onChange?.({ type, nativeEvent }, new Date(timestamp))
  }
}

/** A native date and time picker. */
export function DatePicker(props: DatePickerProps) {
  const {
    value,
    onChange,
    onValueChange,
    onDismiss,
    onNeutralButtonPress,
    minimumDate,
    maximumDate,
    accentColor,
    textColor,
    positiveButton,
    negativeButton,
    neutralButton,
    ...rest
  } = props
  // `!= null` because JavaScript callers may pass null, as in React Native.
  if (props.timeZoneName != null && props.timeZoneOffsetInMinutes != null) {
    throw new Error('DatePicker: `timeZoneName` and `timeZoneOffsetInMinutes` cannot be specified at the same time.')
  }
  const isUnsupportedCountdown = props.mode === 'countdown' && Platform.OS === 'android'
  useEffect(() => {
    if (__DEV__ && isUnsupportedCountdown) {
      console.warn('DatePicker: `mode="countdown"` is iOS only. The picker shows nothing on Android.')
    }
  }, [isUnsupportedCountdown])
  const committedProps = useRef(props)

  useLayoutEffect(() => {
    committedProps.current = props
  })

  const attach = useCallback((view: NativeDatePickerView | null) => {
    if (view === null) {
      return
    }
    const subscription = view.addOnPickerEventListener((event) => emit(committedProps.current, event))
    return () => subscription.remove()
  }, [])

  return (
    <DatePickerHost
      {...rest}
      ref={attach}
      value={value.getTime()}
      minimumDate={minimumDate?.getTime()}
      maximumDate={maximumDate?.getTime()}
      accentColor={optionalColor(accentColor)}
      textColor={optionalColor(textColor)}
      timeZoneName={props.timeZoneName ?? undefined}
      timeZoneOffsetInMinutes={props.timeZoneOffsetInMinutes ?? undefined}
      positiveButton={nativeButton(positiveButton)}
      negativeButton={nativeButton(negativeButton)}
      neutralButton={nativeButton(neutralButton)}
    />
  )
}
