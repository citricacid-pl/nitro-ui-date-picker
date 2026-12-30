# Changelog

## 0.3.1 - 2026-12-30

- Android: the date dialog of `compact` fills its whole width in portrait. Before, a strip of background could show on the right, beside the header.

## 0.3.0 - 2026-12-17

- Android: a `disabled` calendar (`inline`) no longer reacts to taps on its days.
- New component `DateRangePicker` for a start and an end date: a calendar on iOS, the Material 3 range dialog on Android.
- iOS: new `mode="countdown"`, which picks a duration.
- Android: new prop `design`. `design="material"` opens the Material 3 dialogs from `compact`.
- Android: picking a date no longer crashes when `minimumDate` is after `maximumDate`. Both limits are then ignored, as on iOS.
- New peer dependency `nitro-ui-core`, which every NitroUI app already has.
- Docs: a shorter README, and a [docs folder](https://github.com/citricacid-pl/nitro-ui-date-picker/tree/main/docs) with a gallery, the props reference and a migration guide.

## 0.2.0 - 2026-12-17

The API now matches `@react-native-community/datetimepicker` more closely.

- **Breaking:** `onChange` is called with `(event, date)` instead of `(date)`, and also when a `compact` picker closes or the neutral button is pressed. See [Migrating](https://github.com/citricacid-pl/nitro-ui-date-picker#from-01-to-02).
- New callbacks `onValueChange`, `onDismiss` and `onNeutralButtonPress`.
- New props `timeZoneName`, `timeZoneOffsetInMinutes`, `textColor` (with `spinner`) and `testID`.
- iOS: `compact` is measured again when the date changes. Before, a wider date fell back to a shorter format.
- Android: new props `positiveButton`, `negativeButton`, `neutralButton`, `title` and `firstDayOfWeek`.

## 0.1.3 - 2026-12-15

- iOS: the picker is measured again when the text size (Dynamic Type) changes while the app is running. Before, `compact` was clipped until the app restarted.
- iOS: `compact` with a `locale` other than the device's shows the full date, centered. Before, it was measured for the device's locale, so the date could fall back to a shorter format and sit off-center.
- iOS: a `disabled` picker no longer reacts to VoiceOver. Before, double-tapping a `compact` one opened its popover, and the wheels could be changed. It is now read as one dimmed element with its value.
- Android: the pickers follow a font size change while the app is running. Before, they kept the old text size until the app restarted.
- Android: the date of a `compact` picker no longer wraps and gets cut off when layout rounds the button's width down by a pixel.

## 0.1.2 - 2026-12-13

Release workflow added to CI

## 0.1.1 - 2026-12-13

README update: installation from npm.

## 0.1.0 - 2026-12-11

First version.

- `DatePicker` component with the `@react-native-community/datetimepicker` API: `value`, `onChange`, `mode` (`date`, `time`, `datetime`), `display` (`default`, `compact`, `inline`, `spinner`), `minimumDate`, `maximumDate`, `locale`, `minuteInterval`, `disabled`, `is24Hour`, `themeVariant` and `accentColor`.
- iOS: `UIDatePicker`, iOS 16+.
- Android: the framework `DatePicker` and `TimePicker` widgets, with dialogs for `compact`. Android 8.0+ on 64-bit devices.
- Example app with an inline calendar, a spinner limited to 30 days, and a screen with time, date-and-time, compact and disabled pickers.
