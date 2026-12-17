# Migrating

- [From `@react-native-community/datetimepicker`](#from-react-native-communitydatetimepicker)
- [Coming from Expo](#coming-from-expo)
- [From 0.1 to 0.2](#from-01-to-02)

## From `@react-native-community/datetimepicker`

Compared with version 9. Most props keep their names and meaning. The main difference is on Android, where the React Native component opens a dialog as soon as it renders. Here the picker is a view on both platforms.

### 1. Replace the import

```diff
- import DateTimePicker, { type DateTimePickerEvent } from '@react-native-community/datetimepicker'
+ import { DatePicker, type DateTimePickerEvent } from 'nitro-ui-date-picker'
```

### 2. Drop the state that shows the picker

With `display="compact"` the picker is a button with the current value. It opens the platform's dialog on Android and a popover on iOS.

```tsx
// React Native
const [date, setDate] = useState(() => new Date())
const [show, setShow] = useState(false)

<Button title={date.toDateString()} onPress={() => setShow(true)} />
{show && (
  <DateTimePicker
    value={date}
    onValueChange={(_, date) => {
      setShow(false)
      setDate(date)
    }}
    onDismiss={() => setShow(false)}
    timeZoneName="Europe/Warsaw"
  />
)}
```

```tsx
// NitroUI
const [date, setDate] = useState(() => new Date())

<DatePicker
  value={date}
  onValueChange={(_, date) => setDate(date)}
  display="compact"
  timeZoneName="Europe/Warsaw"
/>
```

Calls to `DateTimePickerAndroid.open()` become the same `compact` picker:

```tsx
// React Native
const open = () =>
  DateTimePickerAndroid.open({ value: date, mode: 'time', is24Hour: true, onValueChange: (_, date) => setDate(date) })

<Button title="Pick a time" onPress={open} />
```

```tsx
// NitroUI
<DatePicker value={date} onValueChange={(_, date) => setDate(date)} mode="time" display="compact" is24Hour />
```

To pick a date and a time on Android, React Native needs two dialogs, one after the other. Here `mode="datetime"` works on both platforms.

### 3. Check the callbacks

Handlers keep their signatures:

- `onValueChange(event, date)`, `onDismiss()` and `onNeutralButtonPress()` work as in React Native, with one difference: on iOS, `onDismiss` follows every closed `compact` popover, also after a date was picked. Don't use it to undo a choice.
- `onChange(event, date)` still works, with `event.type` `'set'`, `'dismissed'` or `'neutralButtonPressed'`. React Native deprecates it, so prefer the specific callbacks. Each one replaces `onChange` for its event.

### 4. Check the props that differ

| React Native | Here |
| --- | --- |
| Default export `DateTimePicker` | Named export `DatePicker` |
| `DateTimePickerAndroid.open()` / `dismiss()` | Not available. Use `display="compact"`. |
| `display="calendar"` / `"clock"` (Android) | `display="inline"` |
| `display="default"` on Android opens a dialog | Shows the calendar or the clock in place. Use `"compact"` for the dialog. |
| `display="spinner"` on Android opens a dialog | Shows the wheels in place |
| `mode="datetime"` is iOS only | Both platforms |
| `mode="countdown"` is iOS only | The same |
| `minimumDate` and `maximumDate` limit only dates on Android | They also limit times |
| `design="material"` opens the Material 3 pickers | The same, with `display="compact"` |
| `title` needs `design="material"` | Also works with the platform dialogs |
| `neutralButton` | The same, but not in the Material 3 dialogs |
| `locale`, `themeVariant`, `disabled` and `textColor` are iOS only | Also on Android (`textColor` needs Android 10) |
| `style` | NitroUI's `layout` and `style` |
| `initialInputMode`, `fullscreen`, `startOnYearSelection`, `onError` | Not supported |
| Windows and its props | Not supported |

The [props reference](props.md) compares every prop.

### Date ranges

`@react-native-community/datetimepicker` picks a single date. If you picked a range with two pickers, or with another library, see [`DateRangePicker`](props.md#daterangepicker).

## Coming from Expo

NitroUI apps aren't Expo apps, so this package doesn't run in Expo Go or in an Expo development build. Move the screen to a NitroUI app first, then follow [the steps above](#from-react-native-communitydatetimepicker): Expo projects use the same `@react-native-community/datetimepicker`.

| Expo | NitroUI |
| --- | --- |
| `npx expo install @react-native-community/datetimepicker` | `bun add nitro-ui-date-picker`, then `bun run nitro-ui prepare` |
| `npx expo run:ios` / `run:android` | `bun run ios` / `bun run android` |
| The config plugin that sets the Android dialogs' colors | The app's own theme in `android/app/src/main/res/values/styles.xml`. It colors the Material 3 dialogs (`design="material"`) and `DateRangePicker`. |

## From 0.1 to 0.2

`onChange` now receives the event first, as in React Native. Passing a state setter directly no longer works:

```diff
- <DatePicker value={date} onChange={setDate} />
+ <DatePicker value={date} onValueChange={(_, date) => setDate(date)} />
```

`onChange={(event, date) => …}` works too, but React Native deprecates it. It is also called when a `compact` picker closes, so check `event.type === 'set'` before you react to a new date.
