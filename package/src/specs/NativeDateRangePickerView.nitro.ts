import { Android, iOS } from 'nitro-core'
import type { ListenerSubscription } from 'nitro-ui-renderer'
import type { View } from 'nitro-ui-renderer/hybrids'
import type { DatePickerThemeVariant } from './DatePickerThemeVariant'
import type { NativeDateRange } from './NativeDateRange'

export * from '#nitro/NativeDateRangePickerView'

/** Picks a start and an end date: `UICalendarView` on iOS, a button with the Material 3 range dialog on Android. */
@iOS({ language: 'swift', implementation: { className: 'HybridNativeDateRangePickerView' } })
@Android({ language: 'kotlin', implementation: { className: 'HybridNativeDateRangePickerView' } })
export declare class NativeDateRangePickerView extends View {
  public constructor()
  /** In milliseconds since the Unix epoch. Only the day in the device's time zone counts, as in all dates here. */
  startDate: number | undefined
  /** The last day of the range, in milliseconds since the Unix epoch. */
  endDate: number | undefined
  /** In milliseconds since the Unix epoch. */
  minimumDate: number | undefined
  /** In milliseconds since the Unix epoch. */
  maximumDate: number | undefined
  /** A BCP 47 identifier such as `pl-PL`. `undefined` uses the device locale. Android: only for the button. */
  locale: string | undefined
  /** Blocks user interaction. */
  disabled: boolean
  /** First column of the calendar, from 0 (Sunday) to 6 (Saturday). `undefined` follows the locale. */
  firstDayOfWeek: number | undefined
  /** iOS: forces a light or dark calendar. `undefined` follows the app. */
  themeVariant: DatePickerThemeVariant | undefined
  /** iOS: tint of the arrows and today's date, as an unsigned 32-bit 0xRRGGBBAA sRGB number. */
  accentColor: number | undefined
  /** Android: title of the dialog. */
  title: string | undefined
  /** Android: label of the dialog's confirm button. */
  positiveLabel: string | undefined
  /** `accessibilityIdentifier` on iOS, the resource id on Android. */
  testID: string | undefined
  /** Called when the user has picked both dates. Changes from JavaScript emit no events. */
  addOnRangePickedListener(listener: (range: NativeDateRange) => void): ListenerSubscription
  /** Android: called when the dialog closes without a new range. */
  addOnDismissListener(listener: () => void): ListenerSubscription
}
