# nitro-ui-date-picker

[![CI](https://github.com/citricacid-pl/nitro-ui-date-picker/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/citricacid-pl/nitro-ui-date-picker/actions/workflows/ci.yml)
[![npm](https://img.shields.io/npm/v/nitro-ui-date-picker)](https://www.npmjs.com/package/nitro-ui-date-picker)
[![nitro.directory](https://img.shields.io/badge/nitro.directory-listed-blue)](https://nitro.directory)

Native date, time and date range pickers for [NitroUI](https://nitro-ui.com) apps: `UIDatePicker` on iOS, the platform's date and time pickers on Android.

The API follows [`@react-native-community/datetimepicker`](https://github.com/react-native-datetimepicker/datetimepicker), so porting an existing React Native or Expo screen takes few changes. It's the community answer to [margelo/nitro-ui#1291](https://github.com/margelo/nitro-ui/issues/1291). It's also listed on [nitro.directory](https://nitro.directory), the community directory of NitroUI packages.

| | Inline calendar | Spinner with a 30-day limit |
| --- | --- | --- |
| iOS | <img src="docs/ios-inline.png" width="260" alt="Inline date picker on iOS"> | <img src="docs/ios-spinner.png" width="260" alt="Spinner date picker clamped to its maximum date on iOS"> |
| Android | <img src="docs/android-inline.png" width="260" alt="Inline date picker on Android"> | <img src="docs/android-spinner.png" width="260" alt="Spinner date picker clamped to its maximum date on Android"> |

The example app's **Modes** tab shows a time spinner with 15-minute steps between 9 AM and 5 PM, a compact date-and-time picker limited to the next 7 days, a dark compact picker with an orange accent, and a disabled picker:

| iOS | Android |
| --- | --- |
| <img src="docs/ios-modes.png" width="260" alt="Time, date-and-time, compact and disabled pickers on iOS"> | <img src="docs/android-modes.png" width="260" alt="Time, date-and-time, compact and disabled pickers on Android"> |

`DateRangePicker` is a calendar on iOS and the Material 3 range dialog on Android:

| iOS | Android |
| --- | --- |
| <img src="docs/ios-range.png" width="260" alt="Date range calendar on iOS"> | <img src="docs/android-range.png" width="260" alt="Material 3 date range dialog on Android"> |

## Platform status

| Platform | Status |
| --- | --- |
| iOS 16+ | ✅ All display styles and modes, `DateRangePicker`, limits, locale, minute steps, time zones, `disabled`, `themeVariant`, `accentColor` and `textColor`. Tested on the iPhone 17 simulator (iOS 27). |
| Android 8+ | ✅ All display styles and modes except `countdown`, `DateRangePicker`, the Material 3 dialogs, limits, locale, minute steps, time zones, `disabled`, `is24Hour`, `themeVariant`, `textColor` and dialog buttons. Tested on an Android 17 emulator; not yet on a physical device. |

## Requirements

- NitroUI 0.6 or newer (`nitro-ui-renderer` 0.6+, `nitro-core` 1.0 alpha, `react` 19).
- iOS 16 or newer.
- Android 8.0 or newer (`minSdk` 26), on **64-bit devices only**: `arm64-v8a` phones and `x86_64` emulators. This limit comes from NitroUI itself, which builds no 32-bit native libraries. Phones that run a 32-bit Android build, such as the Redmi 8A, aren't supported even when their CPU is 64-bit. To check a device, run:

  ```sh
  adb shell getprop ro.product.cpu.abilist
  ```

  The list must include `arm64-v8a`.

## Installation

```sh
bun add nitro-ui-date-picker
bun run nitro-ui prepare
```

Then rebuild the native app (`bun run ios --device <UDID>` or `bun run android --device <serial>`). NitroUI autolinks the package's Swift and Kotlin code during `prepare`.

Peer dependencies: `nitro-ui-renderer` and `nitro-ui-core` 0.6+ (both in every NitroUI app), `nitro-core` 1.0 alpha, `react` 19.

## Usage

```tsx
import { useState } from 'react'
import { Text, View } from 'nitro-ui-renderer'
import { DatePicker } from 'nitro-ui-date-picker'

export function DeliveryDate() {
  const [date, setDate] = useState(() => new Date())
  return (
    <View layout={{ padding: 16 }}>
      <DatePicker
        value={date}
        onValueChange={(_, date) => setDate(date)}
        mode="date"
        display="inline"
        minimumDate={new Date()}
        locale="en-US"
        layout={{ alignSelf: 'stretch' }}
      />
      <Text>{date.toDateString()}</Text>
    </View>
  )
}
```

`DatePicker` is controlled: it shows `value` and reports the user's choice through `onValueChange` or `onChange`. Setting `value` from JavaScript never fires them. The picker sizes itself from its native content; `layout` props override that size. It also accepts NitroUI's shared view props (`layout`, `style`, `gestureRecognizers`).

`onDismiss` differs between the platforms: on Android it means the dialog was closed without picking, while on iOS it follows every closed `compact` popover, also after `onValueChange`.

### Date range

```tsx
import { useState } from 'react'
import { DateRangePicker, type DateRange } from 'nitro-ui-date-picker'

export function Stay() {
  const [stay, setStay] = useState<DateRange>()
  return (
    <DateRangePicker
      startDate={stay?.startDate}
      endDate={stay?.endDate}
      onChange={setStay}
      minimumDate={new Date()}
      title="Your stay"
    />
  )
}
```

On iOS it's a calendar: the first tap picks the start, the second one the end. A tap before the start, or after the range is complete, starts a new range. On Android it's a button that opens the Material 3 range dialog. `onChange` is called once both dates are picked. See [its props](#daterangepicker-props).

### Material 3 on Android

The `compact` dialogs are the platform's by default. With `design="material"` they are the Material 3 pickers, in the colors of your app's theme:

```tsx
<DatePicker value={date} onValueChange={(_, date) => setDate(date)} mode="datetime" display="compact" design="material" />
```

<img src="docs/android-material.png" width="260" alt="Material 3 date dialog on Android">

These dialogs and `DateRangePicker` need an app theme that inherits from a Material Components theme, such as `Theme.Material3.DayNight.NoActionBar` in the NitroUI template. With another theme `design="material"` falls back to the platform dialogs, and `DateRangePicker` doesn't open; both log a warning. They add no dependency: NitroUI 0.6 itself ships Material Components.

### Countdown on iOS

`mode="countdown"` picks a duration of 1 minute to 23 hours and 59 minutes. As in React Native, the hours and minutes of `value` are the duration:

```tsx
const [timer, setTimer] = useState(() => new Date(2026, 0, 1, 1, 30)) // 1 h 30 min

<DatePicker value={timer} onValueChange={(_, date) => setTimer(date)} mode="countdown" minuteInterval={5} />
<Text>{`${timer.getHours()} h ${timer.getMinutes()} min`}</Text>
```

It always shows wheels and ignores `minimumDate` and `maximumDate`. On Android the picker stays empty and logs a warning.

## Props

| Prop | Type | Default | `@react-native-community/datetimepicker` |
| --- | --- | --- | --- |
| `value` | `Date` | required | Same. |
| `onValueChange` | `(event, date: Date) => void` | – | Same: called when the user picks a date. `event.nativeEvent` has `timestamp` and `utcOffset` (in minutes). |
| `onDismiss` | `() => void` | – | Same: called when a `compact` picker closes. On Android only when nothing was picked, on iOS every time the popover closes. |
| `onNeutralButtonPress` | `() => void` | – | Same: Android only. |
| `onChange` | `(event, date: Date) => void` | – | Same: one callback for all of the above, with `event.type` `'set'`, `'dismissed'` or `'neutralButtonPressed'`. RN deprecates it, so prefer the specific callbacks. The three specific callbacks replace it for their events. |
| `mode` | `'date' \| 'time' \| 'datetime' \| 'countdown'` | `'date'` | Same values. `datetime` also works on Android here: the date part sits above the time part, or the two buttons sit side by side for `compact`. `countdown` is iOS only, as in RN. |
| `display` | `'default' \| 'compact' \| 'inline' \| 'spinner'` | `'default'` | Uses the iOS names on both platforms. On Android `inline` shows the calendar or clock (`calendar` / `clock` in RN), and `compact` is a button that opens the platform dialog (RN's Android `default`). |
| `design` | `'default' \| 'material'` | `'default'` | Same: Android only. Here it applies to the `compact` dialogs. |
| `minimumDate` | `Date` | – | Same. |
| `maximumDate` | `Date` | – | Same. |
| `locale` | `string` (BCP 47, e.g. `'pl-PL'`) | device locale | iOS-only in RN; here on both platforms. |
| `minuteInterval` | `number` (1–30, a divisor of 60) | `1` | iOS-only in RN; here on both platforms. On Android the spinner shows only these minutes, and minutes picked on the clock are rounded to the nearest step. |
| `disabled` | `boolean` | `false` | Same. |
| `is24Hour` | `boolean` | device setting | Same: Android only. iOS takes the clock format from the locale. |
| `themeVariant` | `'light' \| 'dark'` | app appearance | iOS-only in RN; here on both platforms. On iOS the popover of `compact` follows the app's appearance. |
| `accentColor` | `ColorValue` | system tint | Same: iOS only. On Android the pickers use the platform theme's accent color. |
| `textColor` | `ColorValue` | platform color | Text color of `spinner`. iOS-only in RN; here also on Android 10+. |
| `timeZoneName` | `string` (IANA, e.g. `'Europe/Warsaw'`) | device time zone | Same. |
| `timeZoneOffsetInMinutes` | `number` | – | Same. Prefer `timeZoneName`, which follows daylight saving time. Passing both throws, as in RN. |
| `firstDayOfWeek` | `0`–`6` (0 is Sunday) | from the locale | Same: Android only. |
| `positiveButton`, `negativeButton`, `neutralButton` | `{ label?: string, textColor?: ColorValue }` | platform buttons, no neutral one | Same: Android only, in the `compact` dialogs. The Material 3 dialogs use only the labels, and have no neutral button. |
| `title` | `string` | – | Android only, in the `compact` dialogs. |
| `testID` | `string` | – | `accessibilityIdentifier` on iOS. On Android the resource id, also in the date dialog and the Material 3 dialogs. |
| `layout`, `style`, … | NitroUI shared view props | – | Replace RN's `style`. |

Not supported from the RN API: the imperative `DateTimePickerAndroid`, `initialInputMode` and `fullscreen`. See [Migrating](#migrating).

### `DateRangePicker` props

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

### iOS display styles

| `display` | `UIDatePickerStyle` |
| --- | --- |
| `default` | `.automatic` |
| `compact` | `.compact` |
| `inline` | `.inline` |
| `spinner` | `.wheels` |

### Android display styles

| `display` | Android widget |
| --- | --- |
| `default`, `inline` | Embedded `DatePicker` (calendar) and `TimePicker` (clock) |
| `spinner` | The same widgets in spinner mode (Holo theme) |
| `compact` | A button with the formatted value that opens `DatePickerDialog` / `TimePickerDialog`. The dialogs use the platform's light or dark theme, not the app's Material Components theme. With `design="material"` it opens the Material 3 pickers, which follow the app's theme and the device's language; `themeVariant` has no effect there, and `locale` only on the button. |

## Migrating

### From `@react-native-community/datetimepicker`

Most props keep their names and meaning. This is the same screen before and after:

```tsx
// React Native
import DateTimePicker, { type DateTimePickerEvent } from '@react-native-community/datetimepicker'

const onChange = (event: DateTimePickerEvent, date?: Date) => {
  setShow(false)
  if (event.type === 'set' && date) setDate(date)
}

<Button title={date.toDateString()} onPress={() => setShow(true)} />
{show && <DateTimePicker value={date} onChange={onChange} timeZoneName="Europe/Warsaw" />}
```

```tsx
// NitroUI
import { DatePicker } from 'nitro-ui-date-picker'

<DatePicker
  value={date}
  onValueChange={(_, date) => setDate(date)}
  display="compact"
  timeZoneName="Europe/Warsaw"
/>
```

What differs:

| React Native | Here |
| --- | --- |
| Default export `DateTimePicker` | Named export `DatePicker`. The event types keep their names: `DateTimePickerEvent` and `DateTimePickerChangeEvent`. |
| On Android, rendering the component opens a dialog | The picker is a view on both platforms. Use `display="compact"` for a button that opens the dialog, and drop the `show` state. |
| `DateTimePickerAndroid.open()` / `dismiss()` | Not available. Use `display="compact"`. |
| `display="calendar"` / `"clock"` (Android) | `display="inline"` |
| `date` in `onChange` is `Date \| undefined` | Always a `Date` |
| `onChange` is deprecated in favor of `onValueChange`, `onDismiss` and `onNeutralButtonPress` | The same. Existing `onChange` handlers keep working, but prefer the specific callbacks in new code. Each replaces `onChange` for its event, as in RN. |
| `title` needs `design="material"` | Works with the platform dialogs |
| `textColor` is iOS only | Also works on Android 10+ |
| `style` | `layout` and `style` of NitroUI |
| `initialInputMode`, `fullscreen`, `startOnYearSelection`, `onError` | Not supported |

### From 0.1 to 0.2

`onChange` now receives the event first, as in React Native. Passing a state setter directly no longer works:

```diff
- <DatePicker value={date} onChange={setDate} />
+ <DatePicker value={date} onValueChange={(_, date) => setDate(date)} />
```

`onChange={(event, date) => …}` works too, but RN deprecates it. It is also called when a `compact` picker closes, so check `event.type === 'set'` before you react to a new date.

## Repository layout

```
package/   the library (npm package nitro-ui-date-picker)
  src/       TypeScript: the Nitro spec and the React component
  ios/       Swift implementation (UIDatePicker)
  android/   Kotlin implementation
  nitrogen/  bindings generated by Nitrogen (`bun run specs`)
example/   a NitroUI app with screens of pickers, using ../package
docs/      screenshots
.github/   CI: typecheck, unit tests, generated bindings up to date, package contents, E2E tests
```

## Development

```sh
cd package && bun install && bun run specs && bun run typecheck && bun run test
cd ../example && bun install
bun run start          # dev server, then press i
# or, without a dev server:
bun run ios --device <UDID> --release
```

After changing the spec in `package/src/specs/`, run `bun run specs` in `package/` and `bun run nitro-ui prepare` in `example/`.

### Tests

- **Unit tests** of the JavaScript layer are in `package/test/` and run with `bun run test`.
- **E2E tests** are [Maestro](https://maestro.dev) flows in `example/e2e/`. They drive the example app's **Tests** tab, where the dates are fixed. Install a Release build on a simulator or an emulator (a Debug build needs the dev server), then run them in `example/`:

  ```sh
  bun run ios --device <UDID> --release   # or: bun run android --device <serial> --release
  maestro --device <UDID or serial> test e2e
  ```

CI runs the unit tests and the Android E2E tests on every pull request. The iOS E2E tests run on `main`, so a release needs them to pass too, or on any branch when you start the CI workflow by hand.

## Releasing

1. Describe the changes under a `## Unreleased` heading in [CHANGELOG.md](package/CHANGELOG.md) and merge them into `main`.
2. Wait for CI to pass and review what has changed since the last release tag.
3. In **Actions → Release → Run workflow**, pick `patch`, `minor` or `major`. The workflow bumps the version, commits and tags it.
4. Approve the publish job (the `npm` environment).
5. Approve the staged version with 2FA on npmjs.com (**Staged Packages**). It is public only after this step.

## Roadmap

- Test on physical Android devices.

## Changelog

See [CHANGELOG.md](package/CHANGELOG.md).

## License

MIT
