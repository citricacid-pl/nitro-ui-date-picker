# nitro-ui-date-picker

Native date, time and date range pickers for [NitroUI](https://nitro-ui.com) apps: `UIDatePicker` on iOS, the platform's date and time pickers on Android.

The API follows [`@react-native-community/datetimepicker`](https://github.com/react-native-datetimepicker/datetimepicker), so porting an existing React Native or Expo screen takes few changes. It's the community answer to [margelo/nitro-ui#1291](https://github.com/margelo/nitro-ui/issues/1291). It's also listed on [nitro.directory](https://nitro.directory), the community directory of NitroUI packages.

| | iOS | Android |
| --- | --- | --- |
| Inline calendar | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/screenshots/ios/date-inline.png" width="260" alt="Inline calendar on iOS"> | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/screenshots/android/date-inline.png" width="260" alt="Inline calendar on Android"> |
| Wheels | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/screenshots/ios/date-spinner.png" width="260" alt="Date wheels on iOS"> | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/screenshots/android/date-spinner.png" width="260" alt="Date wheels on Android"> |
| Date range | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/screenshots/ios/range-selected.png" width="260" alt="Date range calendar on iOS"> | <img src="https://raw.githubusercontent.com/citricacid-pl/nitro-ui-date-picker/main/docs/screenshots/android/range-dialog.png" width="260" alt="Material 3 date range dialog on Android"> |

The [gallery](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/gallery.md) shows every mode and display style, light and dark.

## Platform status

| Platform | Status |
| --- | --- |
| iOS 16+ | ✅ All display styles and modes, `DateRangePicker`, limits, locale, minute steps, time zones, `disabled`, `themeVariant`, `accentColor` and `textColor`. Tested on the iPhone 17 simulator (iOS 27) and, except for `DateRangePicker` and `countdown`, on an iPhone 12 mini (iOS 27.2). |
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
import { DatePicker } from 'nitro-ui-date-picker'

export function DeliveryDate() {
  const [date, setDate] = useState(() => new Date())
  return (
    <DatePicker
      value={date}
      onValueChange={(_, date) => setDate(date)}
      mode="date"
      display="inline"
      minimumDate={new Date()}
      layout={{ alignSelf: 'stretch' }}
    />
  )
}
```

- `mode`: `date`, `time`, `datetime` or, on iOS, `countdown`.
- `display`: `inline` (calendar or clock), `spinner` (wheels) or `compact` (a button that opens a popover on iOS and a dialog on Android).

The picker is controlled: it shows `value` and reports the user's choice. All props are in the [props reference](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/props.md).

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

On iOS it's a calendar: the first tap picks the start, the second one the end. A tap before the start, or after the range is complete, starts a new range. On Android it's a button that opens the Material 3 range dialog. `onChange` is called once both dates are picked.

### Material 3 on Android

The `compact` dialogs are the platform's by default. With `design="material"` they are the Material 3 pickers, in the colors of your app's theme:

```tsx
<DatePicker value={date} onValueChange={(_, date) => setDate(date)} display="compact" design="material" />
```

They and `DateRangePicker` need an app theme that inherits from a Material Components theme, as in the NitroUI template ([details](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/props.md#behavior)). They add no dependency: NitroUI 0.6 itself ships Material Components.

### Countdown on iOS

`mode="countdown"` picks a duration. As in React Native, the hours and minutes of `value` are the duration:

```tsx
const [timer, setTimer] = useState(() => new Date(2026, 0, 1, 1, 30)) // 1 h 30 min

<DatePicker value={timer} onValueChange={(_, date) => setTimer(date)} mode="countdown" minuteInterval={5} />
```

## Documentation

- [Gallery](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/gallery.md): every mode and display style on both platforms
- [Props](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/props.md): the full reference
- [Migrating](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/migrating.md): from `@react-native-community/datetimepicker` or Expo, with the code before and after
- [Development](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/development.md): building, tests and Storybook with stories for every mode

## Migrating

### From `@react-native-community/datetimepicker`

Most props keep their names and meaning. The picker is a view on both platforms, so on Android use `display="compact"` in place of the dialog that opens on render. The [migration guide](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/migrating.md) goes step by step.

### From 0.1 to 0.2

`onChange` now receives the event first. Change `onChange={setDate}` to `onValueChange={(_, date) => setDate(date)}` ([details](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/docs/migrating.md#from-01-to-02)).

## Roadmap

- Test on physical Android devices.

## Changelog

See [CHANGELOG.md](https://github.com/citricacid-pl/nitro-ui-date-picker/blob/main/package/CHANGELOG.md).

## License

MIT
