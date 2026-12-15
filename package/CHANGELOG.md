# Changelog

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
