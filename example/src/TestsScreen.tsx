import { useMemo, useState, type ReactNode } from 'react'
import { DatePicker, type DatePickerProps } from 'nitro-ui-date-picker'
import { ScrollView, ScrollViewContent, TapGestureRecognizer, Text, useColorScheme, useSafeAreaInsets, View } from 'nitro-ui-renderer'

// The screen that the Maestro flows in e2e/ drive. Dates are fixed and in UTC, so a flow gives the same result on any
// day and device.
const START = new Date('2026-03-10T10:00:00Z')
const FROM_JS = new Date('2026-03-12T11:30:00Z')

const base = { locale: 'en-US', timeZoneName: 'UTC', testID: 'picker' } as const
const cases = {
  inline: {
    mode: 'date', display: 'inline',
    minimumDate: new Date('2026-03-05T00:00:00Z'), maximumDate: new Date('2026-03-25T23:59:00Z'),
  },
  spinner: {
    mode: 'date', display: 'spinner',
    minimumDate: new Date('2026-03-09T00:00:00Z'), maximumDate: new Date('2026-03-12T23:59:00Z'),
  },
  time: {
    mode: 'time', display: 'spinner', minuteInterval: 15, is24Hour: true,
    minimumDate: new Date('2026-03-10T09:00:00Z'), maximumDate: new Date('2026-03-10T11:30:00Z'),
  },
  datetime: { mode: 'datetime', display: 'spinner', is24Hour: true },
  compact: { mode: 'datetime', display: 'compact', is24Hour: true },
  disabled: { mode: 'date', display: 'inline', disabled: true },
} satisfies Record<string, Partial<DatePickerProps>>

type Case = keyof typeof cases

function Button({ onPress, children }: { onPress: () => void; children: string }) {
  const colorScheme = useColorScheme()
  const gestures = useMemo(() => {
    const tap = new TapGestureRecognizer()
    tap.onTap = onPress
    return [tap]
  }, [onPress])
  return (
    <View
      style={{ cornerRadius: 12, background: 'rgba(120, 120, 128, 0.16)' }}
      layout={{ margin: 4, paddingVertical: 8, paddingHorizontal: 12 }}
      gestureRecognizers={gestures}
    >
      <Text color={colorScheme === 'dark' ? 'white' : 'black'} numberOfLines={1} iosRenderer="core-text">{children}</Text>
    </View>
  )
}

function Row({ children }: { children: ReactNode }) {
  return <View layout={{ flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'center' }}>{children}</View>
}

function TestCase({ name }: { name: Case }) {
  const colorScheme = useColorScheme()
  const color = colorScheme === 'dark' ? 'white' : 'black'
  const [value, setValue] = useState(START)
  const [changes, setChanges] = useState(0)
  const onValueChange = (_: unknown, date: Date) => {
    setValue(date)
    setChanges((count) => count + 1)
  }
  return (
    <View layout={{ alignItems: 'center', alignSelf: 'stretch' }}>
      <Text color={color} layout={{ marginTop: 8 }} numberOfLines={1} iosRenderer="core-text">
        {`Value: ${value.toISOString().slice(0, 16).replace('T', ' ')}`}
      </Text>
      <Text color={color} layout={{ marginTop: 4 }} numberOfLines={1} iosRenderer="core-text">
        {changes === 0 ? 'No changes' : 'Changed by user'}
      </Text>
      <Button onPress={() => setValue(FROM_JS)}>Set from JS</Button>
      <DatePicker
        {...base}
        {...cases[name]}
        value={value}
        onValueChange={onValueChange}
        layout={{ marginTop: 8, alignSelf: cases[name].display === 'compact' ? 'center' : 'stretch' }}
      />
    </View>
  )
}

export function TestsScreen() {
  const insets = useSafeAreaInsets()
  const [name, setName] = useState<Case>('inline')
  return (
    <ScrollView layout={{ alignSelf: 'stretch' }} contentInsetAdjustmentBehavior="never">
      <ScrollViewContent
        layout={{ alignItems: 'center', paddingTop: insets.top + 8, paddingBottom: insets.bottom + 8, paddingHorizontal: 16 }}
      >
        <Row>
          {(Object.keys(cases) as Case[]).map((key) => (
            <Button key={key} onPress={() => setName(key)}>{`case ${key}`}</Button>
          ))}
        </Row>
        {/* The key gives every case a new native view and state. */}
        <TestCase key={name} name={name} />
      </ScrollViewContent>
    </ScrollView>
  )
}
