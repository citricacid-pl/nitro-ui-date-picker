# nitro-ui-date-picker

A native date and time picker for [NitroUI](https://nitro-ui.com) apps: `UIDatePicker` on iOS, the platform's date and time pickers on Android.

The API follows [`@react-native-community/datetimepicker`](https://github.com/react-native-datetimepicker/datetimepicker), so porting an existing React Native or Expo screen takes few changes. It's the community answer to [margelo/nitro-ui#1291](https://github.com/margelo/nitro-ui/issues/1291).

| | Inline calendar | Spinner with a 30-day limit |
| --- | --- | --- |
| iOS | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/ios-inline.png" width="260" alt="Inline date picker on iOS"> | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/ios-spinner.png" width="260" alt="Spinner date picker clamped to its maximum date on iOS"> |
| Android | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/android-inline.png" width="260" alt="Inline date picker on Android"> | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/android-spinner.png" width="260" alt="Spinner date picker clamped to its maximum date on Android"> |

## Platform status

| Platform | Status |
| --- | --- |
| iOS 16+ | ✅ Works: inline, compact, spinner (wheels) and the default style, all three modes, limits, locale, change events. |
| Android 8+ | ✅ Inline calendar and spinner in `date` mode tested on an Android 17 emulator: limits, locale, change events. 🚧 `compact` and the `time` / `datetime` modes are built but not yet checked on a device. |

## Requirements

- NitroUI 0.6 or newer (`nitro-ui-renderer` 0.6+, `nitro-core` 1.0 alpha, `react` 19).
- iOS 16 or newer.
- Android 8.0 or newer (`minSdk` 26), on **64-bit devices only**: `arm64-v8a` phones and `x86_64` emulators. This limit comes from NitroUI itself, which builds no 32-bit native libraries. Phones that run a 32-bit Android build, such as the Redmi 8A, aren't supported even when their CPU is 64-bit. To check a device, run:

  ```sh
  adb shell getprop ro.product.cpu.abilist
  ```

  The list must include `arm64-v8a`.

## Installation

> The package isn't on npm yet. Until then, install it from a local checkout:

```sh
bun add nitro-ui-date-picker@file:../path/to/nitro-ui-date-picker/package
bun run nitro-ui prepare
```

Then rebuild the native app (`bun run ios --device <UDID>` or `bun run android --device <serial>`). NitroUI autolinks the package's Swift and Kotlin code during `prepare`.

Peer dependencies: `nitro-ui-renderer` 0.6+, `nitro-core` 1.0 alpha, `react` 19.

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
        onChange={setDate}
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

`DatePicker` is controlled: it shows `value` and reports the user's choice through `onChange`. Setting `value` from JavaScript never fires `onChange`. The picker sizes itself from its native content; `layout` props override that size. It also accepts NitroUI's shared view props (`layout`, `style`, `gestureRecognizers`).

## Props

| Prop | Type | Default | `@react-native-community/datetimepicker` |
| --- | --- | --- | --- |
| `value` | `Date` | required | Same. |
| `onChange` | `(date: Date) => void` | – | `onChange(event, date)`. Here you get the date only, and only for user changes. Android dismissals don't produce events. |
| `mode` | `'date' \| 'time' \| 'datetime'` | `'date'` | Same values. `datetime` also works on Android here: the date part sits above the time part. `countdown` isn't supported yet. |
| `display` | `'default' \| 'compact' \| 'inline' \| 'spinner'` | `'default'` | Uses the iOS names on both platforms. On Android `inline` shows the calendar or clock (`calendar` / `clock` in RN), and `compact` is a button that opens the platform dialog (RN's Android `default`). |
| `minimumDate` | `Date` | – | Same. |
| `maximumDate` | `Date` | – | Same. |
| `locale` | `string` (BCP 47, e.g. `'pl-PL'`) | device locale | iOS-only in RN; here on both platforms. |
| `minuteInterval` | `number` (1–30, a divisor of 60) | `1` | Same. On Android it's currently stored but not applied. |
| `layout`, `style`, … | NitroUI shared view props | – | Replace RN's `style`. |

Not yet supported from the RN API: `timeZoneOffsetInMinutes` / `timeZoneName`, `textColor`, `accentColor`, `themeVariant`, `is24Hour`, `disabled`, and the Android dialog button options.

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
| `compact` | A button with the formatted value that opens `DatePickerDialog` / `TimePickerDialog` |

## Repository layout

```
package/   the library (npm package nitro-ui-date-picker)
  src/       TypeScript: the Nitro spec and the React component
  ios/       Swift implementation (UIDatePicker)
  android/   Kotlin implementation
  nitrogen/  bindings generated by Nitrogen (`bun run specs`)
example/   a NitroUI app showing both pickers, using ../package
docs/      screenshots
```

## Development

```sh
cd package && bun install && bun run specs && bun run typecheck
cd ../example && bun install
bun run start          # dev server, then press i
# or, without a dev server:
bun run ios --device <UDID> --release
```

After changing the spec in `package/src/specs/`, run `bun run specs` in `package/` and `bun run nitro-ui prepare` in `example/`.

## Roadmap

- Check `compact` and the `time` / `datetime` modes on Android; consider `MaterialDatePicker` for `compact`.
- `countdown` mode, time zones, colors, `disabled`.
- Publish to npm.

## License

MIT
