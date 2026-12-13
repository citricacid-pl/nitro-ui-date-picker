# Changelog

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
