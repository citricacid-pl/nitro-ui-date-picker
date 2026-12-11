import { Android, iOS } from 'nitro-core'
import type { ListenerSubscription } from 'nitro-ui-renderer'
import type { View } from 'nitro-ui-renderer/hybrids'
import type { DatePickerDisplay } from './DatePickerDisplay'
import type { DatePickerMode } from './DatePickerMode'
import type { DatePickerThemeVariant } from './DatePickerThemeVariant'

export * from '#nitro/NativeDatePickerView'

/** A native date and time picker: `UIDatePicker` on iOS, the framework date and time widgets on Android. */
@iOS({ language: 'swift', implementation: { className: 'HybridNativeDatePickerView' } })
@Android({ language: 'kotlin', implementation: { className: 'HybridNativeDatePickerView' } })
export declare class NativeDatePickerView extends View {
  public constructor()
  mode: DatePickerMode
  display: DatePickerDisplay
  /** The selected moment in milliseconds since the Unix epoch. Setting it does not emit a change event. */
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
  /** Observes changes the user makes. The value is in milliseconds since the Unix epoch. */
  addOnValueChangedListener(listener: (value: number) => void): ListenerSubscription
}
