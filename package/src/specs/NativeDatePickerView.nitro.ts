import { Android, iOS } from 'nitro-core'
import type { ListenerSubscription } from 'nitro-ui-renderer'
import type { View } from 'nitro-ui-renderer/hybrids'
import type { DatePickerDesign } from './DatePickerDesign'
import type { DatePickerDisplay } from './DatePickerDisplay'
import type { DatePickerMode } from './DatePickerMode'
import type { DatePickerThemeVariant } from './DatePickerThemeVariant'
import type { NativeDatePickerButton } from './NativeDatePickerButton'
import type { NativeDatePickerEvent } from './NativeDatePickerEvent'

export * from '#nitro/NativeDatePickerView'

/** A native date and time picker: `UIDatePicker` on iOS, the framework date and time widgets on Android. */
@iOS({ language: 'swift', implementation: { className: 'HybridNativeDatePickerView' } })
@Android({ language: 'kotlin', implementation: { className: 'HybridNativeDatePickerView' } })
export declare class NativeDatePickerView extends View {
  public constructor()
  mode: DatePickerMode
  display: DatePickerDisplay
  /** Android: `material` opens the Material 3 dialogs from the `compact` display. */
  design: DatePickerDesign
  /**
   * The selected moment in milliseconds since the Unix epoch. Setting it does not emit a change event. In `countdown`
   * mode its hours and minutes in the picker's time zone are the duration.
   */
  value: number
  /** In milliseconds since the Unix epoch. */
  minimumDate: number | undefined
  /** In milliseconds since the Unix epoch. */
  maximumDate: number | undefined
  /** A BCP 47 identifier such as `pl-PL`. `undefined` uses the device locale. */
  locale: string | undefined
  /** Step of the minute wheel, 1–30 and a divisor of 60. Defaults to 1. */
  minuteInterval: number
  /** Blocks user interaction. */
  disabled: boolean
  /** Android: 24-hour clock in the time picker. `undefined` follows the device setting. iOS follows the locale. */
  is24Hour: boolean | undefined
  /** Forces a light or dark picker. `undefined` follows the app. */
  themeVariant: DatePickerThemeVariant | undefined
  /** iOS: tint of the selection and controls, as an unsigned 32-bit 0xRRGGBBAA sRGB number. */
  accentColor: number | undefined
  /** Text color of the `spinner` display, as an unsigned 32-bit 0xRRGGBBAA sRGB number. Android 10 or newer. */
  textColor: number | undefined
  /** An IANA name such as `Europe/Warsaw`. `undefined` or an unknown name uses the device's time zone. */
  timeZoneName: string | undefined
  /** A fixed offset from UTC. Ignored when {@link timeZoneName} is set. */
  timeZoneOffsetInMinutes: number | undefined
  /** Android: first column of the calendar, from 0 (Sunday) to 6 (Saturday). `undefined` follows the locale. */
  firstDayOfWeek: number | undefined
  /** Android: title of the `compact` dialogs. */
  title: string | undefined
  /** Android: confirms the `compact` dialogs. */
  positiveButton: NativeDatePickerButton | undefined
  /** Android: cancels the `compact` dialogs. */
  negativeButton: NativeDatePickerButton | undefined
  /** Android: a third button of the `compact` dialogs. Shown only when it has a label. */
  neutralButton: NativeDatePickerButton | undefined
  /** `accessibilityIdentifier` on iOS, the resource id on Android. */
  testID: string | undefined
  /** Observes what the user does. Changes from JavaScript emit no events. */
  addOnPickerEventListener(listener: (event: NativeDatePickerEvent) => void): ListenerSubscription
}
