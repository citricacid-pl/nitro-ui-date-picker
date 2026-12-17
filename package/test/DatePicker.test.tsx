import { afterEach, expect, mock, spyOn, test } from 'bun:test'
import { act, create, type ReactTestRenderer } from 'react-test-renderer'
import { viewRegistry } from '../node_modules/nitro-ui-renderer/src/ViewRegistry'
import { DatePicker, type DatePickerProps } from '../src'
import type { NativeDatePickerEvent } from '../src/specs/NativeDatePickerEvent'

const MARCH_10 = new Date('2026-03-10T10:00:00Z')
const MARCH_12 = new Date('2026-03-12T10:00:00Z')

type Listener = (event: NativeDatePickerEvent) => void

/** Stands in for the native view: it keeps what the prop setters write and lets a test act as the user. */
class FakeView {
  [prop: string]: unknown
  listeners = new Set<Listener>()

  addOnPickerEventListener(listener: Listener) {
    this.listeners.add(listener)
    return { remove: () => this.listeners.delete(listener) }
  }

  send(type: NativeDatePickerEvent['type'], date: Date, utcOffset = 60) {
    for (const listener of this.listeners) listener({ type, timestamp: date.getTime(), utcOffset })
  }
}

// react-test-renderer logs that it is deprecated. It renders host components without a DOM, which is all this needs.
const consoleError = console.error
spyOn(console, 'error').mockImplementation((...args) => {
  if (!String(args[0]).includes('react-test-renderer is deprecated')) consoleError(...args)
})

let mounted: ReactTestRenderer | undefined

afterEach(async () => {
  await act(() => mounted?.unmount())
  mounted = undefined
})

function hostProps(renderer: ReactTestRenderer) {
  return renderer.root.find((node) => (node.type as unknown) === 'NitroDatePicker').props
}

/** Writes the props to the view with the component's own setters, as NitroUI does on mount and update. */
function applyProps(view: FakeView, props: Record<string, unknown>) {
  const setters = viewRegistry.propSetters['NitroDatePicker'] as Record<string, (view: FakeView, value: unknown) => void>
  for (const [name, value] of Object.entries(props)) setters[name]?.(view, value)
}

async function render(props: DatePickerProps) {
  const view = new FakeView()
  let renderer!: ReactTestRenderer
  await act(() => {
    renderer = create(<DatePicker {...props} />, { createNodeMock: () => view })
  })
  mounted = renderer
  applyProps(view, hostProps(renderer))
  const update = async (next: DatePickerProps) => {
    await act(() => renderer.update(<DatePicker {...next} />))
    applyProps(view, hostProps(renderer))
  }
  return { view, update, unmount: () => act(() => renderer.unmount()) }
}

test('passes dates to the native view as milliseconds', async () => {
  const { view } = await render({ value: MARCH_10, minimumDate: new Date(0), maximumDate: MARCH_12 })
  expect(view.value).toBe(MARCH_10.getTime())
  expect(view.minimumDate).toBe(0)
  expect(view.maximumDate).toBe(MARCH_12.getTime())
})

test('leaves limits that are not given unset', async () => {
  const { view } = await render({ value: MARCH_10 })
  expect(view.minimumDate).toBeUndefined()
  expect(view.maximumDate).toBeUndefined()
})

test('falls back to the defaults when a prop is undefined', async () => {
  const { view } = await render({
    value: MARCH_10, mode: undefined, display: undefined, minuteInterval: undefined, disabled: undefined,
  })
  expect(view).toMatchObject({ mode: 'date', display: 'default', minuteInterval: 1, disabled: false })
})

test('restores the defaults when a prop is removed', async () => {
  const { view, update } = await render({
    value: MARCH_10, mode: 'time', display: 'spinner', minuteInterval: 15, disabled: true,
  })
  expect(view).toMatchObject({ mode: 'time', display: 'spinner', minuteInterval: 15, disabled: true })
  await update({ value: MARCH_10, mode: undefined, display: undefined, minuteInterval: undefined, disabled: undefined })
  expect(view).toMatchObject({ mode: 'date', display: 'default', minuteInterval: 1, disabled: false })
})

test('passes testID and the Android props through', async () => {
  const { view } = await render({
    value: MARCH_10, testID: 'picker', is24Hour: true, firstDayOfWeek: 1, title: 'Pick', timeZoneName: 'Asia/Tokyo',
  })
  expect(view).toMatchObject({
    testID: 'picker', is24Hour: true, firstDayOfWeek: 1, title: 'Pick', timeZoneName: 'Asia/Tokyo',
  })
})

test('processes colors, also of the dialog buttons', async () => {
  const { view } = await render({
    value: MARCH_10, accentColor: 'red', textColor: 0x11223344, neutralButton: { label: 'Clear', textColor: '#00ff00' },
  })
  expect(view.accentColor).toBe(0xff0000ff)
  expect(view.textColor).toBe(0x11223344)
  expect(view.neutralButton).toEqual({ label: 'Clear', textColor: 0x00ff00ff })
  expect(view.positiveButton).toBeUndefined()
})

test('calls onChange with the event and a Date', async () => {
  const onChange = mock()
  const { view } = await render({ value: MARCH_10, onChange })
  view.send('set', MARCH_12)
  expect(onChange.mock.calls).toEqual([
    [{ type: 'set', nativeEvent: { timestamp: MARCH_12.getTime(), utcOffset: 60 } }, MARCH_12],
  ])
})

test('reports dismissed and neutralButtonPressed through onChange', async () => {
  const onChange = mock()
  const { view } = await render({ value: MARCH_10, onChange })
  view.send('dismissed', MARCH_10)
  view.send('neutralButtonPressed', MARCH_10)
  expect(onChange.mock.calls.map(([event]) => event.type)).toEqual(['dismissed', 'neutralButtonPressed'])
})

test('a specific callback replaces onChange for its event', async () => {
  const onChange = mock()
  const onValueChange = mock()
  const onDismiss = mock()
  const onNeutralButtonPress = mock()
  const { view } = await render({ value: MARCH_10, onChange, onValueChange, onDismiss, onNeutralButtonPress })
  view.send('set', MARCH_12)
  view.send('dismissed', MARCH_12)
  view.send('neutralButtonPressed', MARCH_12)
  expect(onValueChange.mock.calls).toEqual([
    [{ nativeEvent: { timestamp: MARCH_12.getTime(), utcOffset: 60 } }, MARCH_12],
  ])
  expect(onDismiss).toHaveBeenCalledTimes(1)
  expect(onNeutralButtonPress).toHaveBeenCalledTimes(1)
  expect(onChange).not.toHaveBeenCalled()
})

test('a new value from JavaScript reaches the view without an event', async () => {
  const onChange = mock()
  const { view, update } = await render({ value: MARCH_10, onChange })
  await update({ value: MARCH_12, onChange })
  expect(view.value).toBe(MARCH_12.getTime())
  expect(onChange).not.toHaveBeenCalled()
})

test('calls the latest callback and keeps a single listener', async () => {
  const first = mock()
  const second = mock()
  const { view, update } = await render({ value: MARCH_10, onChange: first })
  await update({ value: MARCH_10, onChange: second })
  expect(view.listeners.size).toBe(1)
  view.send('set', MARCH_12)
  expect(first).not.toHaveBeenCalled()
  expect(second).toHaveBeenCalledTimes(1)
})

test('removes the listener on unmount', async () => {
  const { view, unmount } = await render({ value: MARCH_10 })
  expect(view.listeners.size).toBe(1)
  await unmount()
  expect(view.listeners.size).toBe(0)
})

test('rejects timeZoneName together with timeZoneOffsetInMinutes', () => {
  const props = { value: MARCH_10, timeZoneName: 'Europe/Warsaw', timeZoneOffsetInMinutes: 0 }
  expect(() => act(() => { create(<DatePicker {...props} />) })).toThrow('cannot be specified at the same time')
})

test('treats null time zones as not given', async () => {
  // JavaScript callers may pass null, as in React Native.
  const props = { value: MARCH_10, timeZoneName: null, timeZoneOffsetInMinutes: 120 } as unknown as DatePickerProps
  const { view } = await render(props)
  expect(view.timeZoneName).toBeUndefined()
  expect(view.timeZoneOffsetInMinutes).toBe(120)
})
