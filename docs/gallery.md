# Gallery

Every mode and display style, from the [Storybook stories](development.md#storybook) on an iPhone 17 simulator (iOS 27) and an Android 17 emulator.

`display="default"` looks like `compact` on iOS and like `inline` on Android.

- [`mode="date"`](#modedate)
- [`mode="time"`](#modetime)
- [`mode="datetime"`](#modedatetime)
- [`mode="countdown"`](#modecountdown)
- [Open `compact` pickers](#open-compact-pickers)
- [`DateRangePicker`](#daterangepicker)

## `mode="date"`

| `display` | iOS, light | iOS, dark | Android, light | Android, dark |
| --- | --- | --- | --- | --- |
| `compact` | <img src="screenshots/ios/date-compact.png" width="200" alt="Compact date picker on iOS, light"> | <img src="screenshots/ios/date-compact-dark.png" width="200" alt="Compact date picker on iOS, dark"> | <img src="screenshots/android/date-compact.png" width="200" alt="Compact date picker on Android, light"> | <img src="screenshots/android/date-compact-dark.png" width="200" alt="Compact date picker on Android, dark"> |
| `inline` | <img src="screenshots/ios/date-inline.png" width="200" alt="Inline date picker on iOS, light"> | <img src="screenshots/ios/date-inline-dark.png" width="200" alt="Inline date picker on iOS, dark"> | <img src="screenshots/android/date-inline.png" width="200" alt="Inline date picker on Android, light"> | <img src="screenshots/android/date-inline-dark.png" width="200" alt="Inline date picker on Android, dark"> |
| `spinner` | <img src="screenshots/ios/date-spinner.png" width="200" alt="Spinner date picker on iOS, light"> | <img src="screenshots/ios/date-spinner-dark.png" width="200" alt="Spinner date picker on iOS, dark"> | <img src="screenshots/android/date-spinner.png" width="200" alt="Spinner date picker on Android, light"> | <img src="screenshots/android/date-spinner-dark.png" width="200" alt="Spinner date picker on Android, dark"> |

## `mode="time"`

On iOS `inline` has no clock: UIKit shows the compact time field.

| `display` | iOS, light | iOS, dark | Android, light | Android, dark |
| --- | --- | --- | --- | --- |
| `compact` | <img src="screenshots/ios/time-compact.png" width="200" alt="Compact time picker on iOS, light"> | <img src="screenshots/ios/time-compact-dark.png" width="200" alt="Compact time picker on iOS, dark"> | <img src="screenshots/android/time-compact.png" width="200" alt="Compact time picker on Android, light"> | <img src="screenshots/android/time-compact-dark.png" width="200" alt="Compact time picker on Android, dark"> |
| `inline` | <img src="screenshots/ios/time-inline.png" width="200" alt="Inline time picker on iOS, light"> | <img src="screenshots/ios/time-inline-dark.png" width="200" alt="Inline time picker on iOS, dark"> | <img src="screenshots/android/time-inline.png" width="200" alt="Inline time picker on Android, light"> | <img src="screenshots/android/time-inline-dark.png" width="200" alt="Inline time picker on Android, dark"> |
| `spinner` | <img src="screenshots/ios/time-spinner.png" width="200" alt="Spinner time picker on iOS, light"> | <img src="screenshots/ios/time-spinner-dark.png" width="200" alt="Spinner time picker on iOS, dark"> | <img src="screenshots/android/time-spinner.png" width="200" alt="Spinner time picker on Android, light"> | <img src="screenshots/android/time-spinner-dark.png" width="200" alt="Spinner time picker on Android, dark"> |

## `mode="datetime"`

| `display` | iOS, light | iOS, dark | Android, light | Android, dark |
| --- | --- | --- | --- | --- |
| `compact` | <img src="screenshots/ios/datetime-compact.png" width="200" alt="Compact date and time picker on iOS, light"> | <img src="screenshots/ios/datetime-compact-dark.png" width="200" alt="Compact date and time picker on iOS, dark"> | <img src="screenshots/android/datetime-compact.png" width="200" alt="Compact date and time picker on Android, light"> | <img src="screenshots/android/datetime-compact-dark.png" width="200" alt="Compact date and time picker on Android, dark"> |
| `inline` | <img src="screenshots/ios/datetime-inline.png" width="200" alt="Inline date and time picker on iOS, light"> | <img src="screenshots/ios/datetime-inline-dark.png" width="200" alt="Inline date and time picker on iOS, dark"> | <img src="screenshots/android/datetime-inline.png" width="200" alt="Inline date and time picker on Android, light"> | <img src="screenshots/android/datetime-inline-dark.png" width="200" alt="Inline date and time picker on Android, dark"> |
| `spinner` | <img src="screenshots/ios/datetime-spinner.png" width="200" alt="Spinner date and time picker on iOS, light"> | <img src="screenshots/ios/datetime-spinner-dark.png" width="200" alt="Spinner date and time picker on iOS, dark"> | <img src="screenshots/android/datetime-spinner.png" width="200" alt="Spinner date and time picker on Android, light"> | <img src="screenshots/android/datetime-spinner-dark.png" width="200" alt="Spinner date and time picker on Android, dark"> |

## `mode="countdown"`

iOS only. It looks the same with every `display`.

| | iOS, light | iOS, dark |
| --- | --- | --- |
| Countdown | <img src="screenshots/ios/countdown.png" width="200" alt="Countdown picker on iOS, light"> | <img src="screenshots/ios/countdown-dark.png" width="200" alt="Countdown picker on iOS, dark"> |

## Open `compact` pickers

On iOS they open in a popover.

| | iOS, light | iOS, dark |
| --- | --- | --- |
| Date | <img src="screenshots/ios/date-popover.png" width="200" alt="Date popover on iOS, light"> | <img src="screenshots/ios/date-popover-dark.png" width="200" alt="Date popover on iOS, dark"> |
| Time | <img src="screenshots/ios/time-popover.png" width="200" alt="Time popover on iOS, light"> | <img src="screenshots/ios/time-popover-dark.png" width="200" alt="Time popover on iOS, dark"> |

On Android they open in a dialog, the platform's or, with `design="material"`, the Material 3 one. The Material 3 dialogs use the colors of the app's theme.

| | Android, light | Android, dark |
| --- | --- | --- |
| Date | <img src="screenshots/android/date-dialog.png" width="200" alt="Platform date dialog on Android, light"> | <img src="screenshots/android/date-dialog-dark.png" width="200" alt="Platform date dialog on Android, dark"> |
| Time | <img src="screenshots/android/time-dialog.png" width="200" alt="Platform time dialog on Android, light"> | <img src="screenshots/android/time-dialog-dark.png" width="200" alt="Platform time dialog on Android, dark"> |
| Date, `design="material"` | <img src="screenshots/android/date-dialog-material.png" width="200" alt="Material 3 date dialog on Android, light"> | <img src="screenshots/android/date-dialog-material-dark.png" width="200" alt="Material 3 date dialog on Android, dark"> |
| Time, `design="material"` | <img src="screenshots/android/time-dialog-material.png" width="200" alt="Material 3 time dialog on Android, light"> | <img src="screenshots/android/time-dialog-material-dark.png" width="200" alt="Material 3 time dialog on Android, dark"> |

## `DateRangePicker`

A calendar on iOS, a button that opens the Material 3 range dialog on Android.

|  | iOS, light | iOS, dark | Android, light | Android, dark |
| --- | --- | --- | --- | --- |
| No range | <img src="screenshots/ios/range-empty.png" width="200" alt="Empty date range picker on iOS, light"> | <img src="screenshots/ios/range-empty-dark.png" width="200" alt="Empty date range picker on iOS, dark"> | <img src="screenshots/android/range-empty.png" width="200" alt="Empty date range picker on Android, light"> | <img src="screenshots/android/range-empty-dark.png" width="200" alt="Empty date range picker on Android, dark"> |
| Selected range | <img src="screenshots/ios/range-selected.png" width="200" alt="Date range picker with a range on iOS, light"> | <img src="screenshots/ios/range-selected-dark.png" width="200" alt="Date range picker with a range on iOS, dark"> | <img src="screenshots/android/range-selected.png" width="200" alt="Date range picker with a range on Android, light"> | <img src="screenshots/android/range-selected-dark.png" width="200" alt="Date range picker with a range on Android, dark"> |

| | Android, light | Android, dark |
| --- | --- | --- |
| Open dialog | <img src="screenshots/android/range-dialog.png" width="200" alt="Material 3 date range dialog on Android, light"> | <img src="screenshots/android/range-dialog-dark.png" width="200" alt="Material 3 date range dialog on Android, dark"> |
