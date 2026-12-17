# Props

- [`DatePicker`](#datepicker)
- [`DateRangePicker`](#daterangepicker)
- [Display styles](#display-styles)

## `DatePicker`

The last column compares each prop with [`@react-native-community/datetimepicker`](https://github.com/react-native-datetimepicker/datetimepicker) 9. See also the [migration guide](migrating.md).

| Prop | Type | Default | `@react-native-community/datetimepicker` |
| --- | --- | --- | --- |
| `value` | `Date` | required | Same. |
| `onValueChange` | `(event, date: Date) => void` | – | Same: called when the user picks a date. `event.nativeEvent` has `timestamp` and `utcOffset` (in minutes). |
| `onDismiss` | `() => void` | – | Differs on iOS: called every time the `compact` popover closes, also after a date was picked. On Android the same as in RN: called when the dialog closes and nothing was picked. |
| `onNeutralButtonPress` | `() => void` | – | Same: Android only. |
| `onChange` | `(event, date: Date) => void` | – | Same, except for the iOS `'dismissed'` event, which follows `onDismiss`: one callback for all of the above, with `event.type` `'set'`, `'dismissed'` or `'neutralButtonPressed'`. RN deprecates it, so prefer the specific callbacks. The three specific callbacks replace it for their events. |
| `mode` | `'date' \| 'time' \| 'datetime' \| 'countdown'` | `'date'` | Same values. `datetime` also works on Android here: the date part sits above the time part, or the two buttons sit side by side for `compact`. `countdown` is iOS only, as in RN. |
| `display` | `'default' \| 'compact' \| 'inline' \| 'spinner'` | `'default'` | Uses the iOS names on both platforms. On Android `inline` shows the calendar or clock (`calendar` / `clock` in RN), and `compact` is a button that opens the platform dialog (RN's Android `default`). |
| `design` | `'default' \| 'material'` | `'default'` | Same: Android only. Here it applies to the `compact` dialogs. |
| `minimumDate`, `maximumDate` | `Date` | – | Same. In RN they limit only the `date` mode on Android; here every mode except `countdown`. |
| `locale` | `string` (BCP 47, e.g. `'pl-PL'`) | device locale | iOS-only in RN; here on both platforms. |
| `minuteInterval` | `number` (1–30, a divisor of 60) | `1` | Same. On Android the spinner shows only these minutes, and minutes picked on the clock are rounded to the nearest step. |
| `disabled` | `boolean` | `false` | iOS-only in RN; here on both platforms. |
| `is24Hour` | `boolean` | device setting | Same: Android only. iOS takes the clock format from the locale. |
| `themeVariant` | `'light' \| 'dark'` | app appearance | iOS-only in RN; here on both platforms. On iOS the popover of `compact` follows the app's appearance. |
| `accentColor` | `ColorValue` | system tint | Same: iOS only. On Android the pickers use the platform theme's accent color. |
| `textColor` | `ColorValue` | platform color | Text color of `spinner`. iOS-only in RN; here also on Android 10+. |
| `timeZoneName` | `string` (IANA, e.g. `'Europe/Warsaw'`) | device time zone | Same. |
| `timeZoneOffsetInMinutes` | `number` | – | Same. Prefer `timeZoneName`, which follows daylight saving time. Passing both throws, as in RN. |
| `firstDayOfWeek` | `0`–`6` (0 is Sunday) | from the locale | Same: Android only. |
| `positiveButton`, `negativeButton`, `neutralButton` | `{ label?: string, textColor?: ColorValue }` | platform buttons, no neutral one | Same: Android only, in the `compact` dialogs. The Material 3 dialogs use only the labels, and have no neutral button. |
| `title` | `string` | – | Android only, in the `compact` dialogs. RN needs `design="material"` for it. |
| `testID` | `string` | – | `accessibilityIdentifier` on iOS. On Android the resource id, also in the date dialog and the Material 3 dialogs. |
| `layout`, `style`, … | NitroUI shared view props | – | Replace RN's `style`. |

Not supported from the RN API: the imperative `DateTimePickerAndroid`, `initialInputMode`, `fullscreen`, `startOnYearSelection` and `onError`. See [Migrating](migrating.md).

### Behavior

- `DatePicker` is controlled: it shows `value` and reports the user's choice through `onValueChange` or `onChange`. Setting `value` from JavaScript never calls them.
- The picker sizes itself from its native content. `layout` props override that size.
- If `minimumDate` is after `maximumDate`, both are ignored.
- In `countdown` the hours and minutes of `value` are the duration, from 1 minute to 23 hours and 59 minutes. It always shows wheels and ignores `minimumDate` and `maximumDate`. On Android the picker stays empty and logs a warning in development.
- `design="material"` and `DateRangePicker` on Android need an app theme that inherits from a Material Components theme, such as `Theme.Material3.DayNight.NoActionBar` in the NitroUI template. With another theme `design="material"` falls back to the platform dialogs, and `DateRangePicker` doesn't open; both log a warning.

### Exported types

The package exports the types of the callbacks and props: `DatePickerProps`, `DateTimePickerEvent`, `DateTimePickerChangeEvent`, `DatePickerButton`, `DatePickerMode`, `DatePickerDisplay`, `DatePickerDesign`, `DatePickerThemeVariant`, `DatePickerEventType`, `DateRangePickerProps` and `DateRange`.

## `DateRangePicker`

Dates count as days in the device's time zone; their time is ignored.

| Prop | Type | Default | |
| --- | --- | --- | --- |
| `startDate`, `endDate` | `Date \| null` | – | The selected range, both days included. They can be the same day. |
| `onChange` | `({ startDate: Date, endDate: Date }) => void` | – | Called when the user has picked both dates. Each is the start of its day. |
| `onDismiss` | `() => void` | – | Android only: called when the dialog closes without a new range. |
| `minimumDate`, `maximumDate` | `Date` | – | The first and the last day that can be picked. |
| `locale` | `string` (BCP 47) | device locale | On Android only for the button. |
| `disabled` | `boolean` | `false` | |
| `firstDayOfWeek` | `0`–`6` (0 is Sunday) | from the locale | |
| `themeVariant`, `accentColor` | as in `DatePicker` | | iOS only. `accentColor` tints the arrows and today's date, not the selected days. On Android the app theme applies. |
| `title` | `string` | Material's title | Android only. |
| `positiveButton` | `{ label?: string }` | Material's label | Android only: the dialog's save button. The full-screen dialog closes with an icon, so there is no `negativeButton`. |
| `testID` | `string` | – | As in `DatePicker`. |
| `layout`, `style`, … | NitroUI shared view props | – | |

## Display styles

Screenshots of each one are in the [gallery](gallery.md).

### iOS

| `display` | `UIDatePickerStyle` |
| --- | --- |
| `default` | `.automatic`, which is the compact style for these modes |
| `compact` | `.compact` |
| `inline` | `.inline` |
| `spinner` | `.wheels` |

### Android

| `display` | Android widget |
| --- | --- |
| `default`, `inline` | Embedded `DatePicker` (calendar) and `TimePicker` (clock) |
| `spinner` | The same widgets in spinner mode (Holo theme) |
| `compact` | A button with the formatted value that opens `DatePickerDialog` / `TimePickerDialog`. The dialogs use the platform's light or dark theme, not the app's Material Components theme. With `design="material"` it opens the Material 3 pickers, which follow the app's theme and the device's language; `themeVariant` has no effect there, and `locale` only on the button. |
