import { useMemo, useState, type ReactNode } from 'react'
import { DatePicker, DateRangePicker, type DateRange, type DateTimePickerEvent } from 'nitro-ui-date-picker'
import { Platform } from 'nitro-ui-core'
import { isLiquidGlassSupported, LiquidGlassView } from 'nitro-ui-glass'
import { Linking } from 'nitro-links'
import { createBottomTabNavigator, NavigationContainer } from 'nitro-ui-navigation'
import { Image, ScrollView, ScrollViewContent, TapGestureRecognizer, Text, useColorScheme, useSafeAreaInsets, View } from 'nitro-ui-renderer'
import calendarIcon from './assets/icons/calendar.svg'
import clockIcon from './assets/icons/clock.svg'
import exploreIcon from './assets/icons/explore.svg'
import homeIcon from './assets/icons/home.svg'
import logo from './assets/logo.svg'
import { TestsScreen } from './TestsScreen'

const Tab = createBottomTabNavigator()
// Android and iOS before 26 have no glass, so buttons get a plain background there.
const buttonBackground = isLiquidGlassSupported ? undefined : 'rgba(120, 120, 128, 0.16)'

function HomeScreen() {
  const colorScheme = useColorScheme()
  const [date, setDate] = useState(() => new Date())
  const label = date.toLocaleDateString('en-US', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
  return (
    <View layout={{ flex: 1, justifyContent: 'center', alignItems: 'center', paddingHorizontal: 16 }}>
      <Text fontSize={22} color={colorScheme === 'dark' ? 'white' : 'black'} numberOfLines={1} iosRenderer="core-text">Inline calendar</Text>
      <DatePicker
        value={date}
        onValueChange={(_, date) => setDate(date)}
        mode="date"
        display="inline"
        locale="en-US"
        layout={{ marginTop: 12, alignSelf: 'stretch' }}
      />
      <Text color={0x666666ff} layout={{ marginTop: 12 }} numberOfLines={1} iosRenderer="core-text">{`Selected: ${label}`}</Text>
    </View>
  )
}

const DAY = 24 * 60 * 60 * 1000

function ExploreScreen() {
  const colorScheme = useColorScheme()
  // The case from margelo/nitro-ui#1291: a delivery date on wheels, limited to the next 30 days.
  const [range] = useState(() => {
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    return { min: today, max: new Date(today.getTime() + 30 * DAY) }
  })
  const [delivery, setDelivery] = useState(() => new Date(range.min.getTime() + DAY))
  const openDocs = useMemo(() => {
    const gesture = new TapGestureRecognizer()
    gesture.onTap = () => {
      Linking.openURL('https://nitro-ui.com').catch(console.error)
    }
    return [gesture]
  }, [])
  return (
    <View layout={{ flex: 1, justifyContent: 'center', alignItems: 'center' }}>
      <Text fontSize={22} color={colorScheme === 'dark' ? 'white' : 'black'} numberOfLines={1} iosRenderer="core-text">Delivery date</Text>
      <DatePicker
        value={delivery}
        onValueChange={(_, date) => setDelivery(date)}
        mode="date"
        display="spinner"
        minimumDate={range.min}
        maximumDate={range.max}
        locale="en-US"
        layout={{ marginTop: 12, alignSelf: 'stretch' }}
      />
      <Text color={0x666666ff} layout={{ marginTop: 8 }} numberOfLines={1} iosRenderer="core-text">{`Delivery: ${delivery.toLocaleDateString('en-US')} (within 30 days)`}</Text>
      <LiquidGlassView
        interactive
        style={{ cornerRadius: 22, background: buttonBackground }}
        layout={{ marginTop: 16, paddingVertical: 12, paddingHorizontal: 20 }}
        gestureRecognizers={openDocs}
      >
        <Text color={colorScheme === 'dark' ? 'white' : 'black'} numberOfLines={1} iosRenderer="core-text">Read the docs</Text>
      </LiquidGlassView>
    </View>
  )
}

const HOUR = 60 * 60 * 1000
const timeFormat: Intl.DateTimeFormatOptions = { hour: 'numeric', minute: '2-digit' }

function Section({ title, value, children }: { title: string; value: string; children: ReactNode }) {
  const colorScheme = useColorScheme()
  return (
    <View layout={{ alignItems: 'center', alignSelf: 'stretch', marginBottom: 28 }}>
      <Text fontSize={17} color={colorScheme === 'dark' ? 'white' : 'black'} numberOfLines={1} iosRenderer="core-text">{title}</Text>
      {children}
      <Text color={0x666666ff} layout={{ marginTop: 8 }} numberOfLines={1} iosRenderer="core-text">{value}</Text>
    </View>
  )
}

function ModesScreen() {
  // The content pads for the safe area itself (Dynamic Island or status bar, tab bar), so it scrolls under neither.
  const insets = useSafeAreaInsets()
  const [limits] = useState(() => {
    const opening = new Date()
    opening.setHours(9, 0, 0, 0)
    const now = new Date()
    now.setSeconds(0, 0)
    return { opening, closing: new Date(opening.getTime() + 8 * HOUR), now, weekLater: new Date(now.getTime() + 7 * DAY) }
  })
  const [time, setTime] = useState(() => new Date(limits.opening.getTime() + 1.5 * HOUR))
  const [moment, setMoment] = useState(() => new Date(limits.now.getTime() + DAY))
  const [date, setDate] = useState(() => new Date())
  const [locked] = useState(() => new Date())
  const [call, setCall] = useState(() => new Date())
  const [lastEvent, setLastEvent] = useState('none')
  const [tinted, setTinted] = useState(() => new Date())
  const onCallChange = (event: DateTimePickerEvent, date: Date) => {
    setLastEvent(`${event.type}, UTC${event.nativeEvent.utcOffset >= 0 ? '+' : ''}${event.nativeEvent.utcOffset / 60}`)
    if (event.type === 'set') setCall(date)
  }
  return (
    <ScrollView layout={{ alignSelf: 'stretch' }} contentInsetAdjustmentBehavior="never">
      <ScrollViewContent
        layout={{
          alignItems: 'center',
          paddingTop: insets.top + 16,
          paddingBottom: insets.bottom + 16,
          paddingLeft: insets.left + 16,
          paddingRight: insets.right + 16,
        }}
      >
        <Section title="Time, 15-minute steps, 9 AM–5 PM" value={`Time: ${time.toLocaleTimeString('en-US', timeFormat)}`}>
          <DatePicker
            value={time}
            onValueChange={(_, date) => setTime(date)}
            mode="time"
            display="spinner"
            minuteInterval={15}
            minimumDate={limits.opening}
            maximumDate={limits.closing}
            locale="en-US"
            layout={{ marginTop: 8, alignSelf: 'stretch' }}
          />
        </Section>
        <Section
          title="Date and time, compact, next 7 days"
          value={`Pickup: ${moment.toLocaleString('en-US', { dateStyle: 'medium', timeStyle: 'short' })}`}
        >
          <DatePicker
            value={moment}
            onValueChange={(_, date) => setMoment(date)}
            mode="datetime"
            display="compact"
            minimumDate={limits.now}
            maximumDate={limits.weekLater}
            is24Hour
            locale="en-US"
            layout={{ marginTop: 8 }}
          />
        </Section>
        <Section title="Compact date, dark, orange accent" value={`Date: ${date.toLocaleDateString('en-US')}`}>
          <DatePicker
            value={date}
            onValueChange={(_, date) => setDate(date)}
            mode="date"
            display="compact"
            themeVariant="dark"
            accentColor="orange"
            locale="en-US"
            layout={{ marginTop: 8 }}
          />
        </Section>
        <Section title="Disabled" value="Taps do nothing">
          <DatePicker value={locked} mode="date" display="compact" disabled locale="en-US" layout={{ marginTop: 8 }} />
        </Section>
        <Section title="Tokyo time, custom dialog on Android" value={`Last event: ${lastEvent}`}>
          <DatePicker
            value={call}
            onChange={onCallChange}
            mode="datetime"
            display="compact"
            minimumDate={limits.now}
            timeZoneName="Asia/Tokyo"
            firstDayOfWeek={1}
            title="Call with Tokyo"
            positiveButton={{ label: 'Save' }}
            negativeButton={{ label: 'Close', textColor: 'red' }}
            neutralButton={{ label: 'Clear', textColor: 'gray' }}
            testID="tokyo-call"
            locale="en-US"
            layout={{ marginTop: 8 }}
          />
          <Text color={0x666666ff} layout={{ marginTop: 8 }} numberOfLines={1} iosRenderer="core-text">{call.toISOString()}</Text>
        </Section>
        <Section title="Text color, UTC-10" value={tinted.toISOString()}>
          <DatePicker
            value={tinted}
            onValueChange={(_, date) => setTinted(date)}
            mode="datetime"
            display="spinner"
            textColor="#d9480f"
            timeZoneOffsetInMinutes={-600}
            locale="en-US"
            layout={{ marginTop: 8, alignSelf: 'stretch' }}
          />
        </Section>
      </ScrollViewContent>
    </ScrollView>
  )
}

function RangeScreen() {
  const insets = useSafeAreaInsets()
  const [limits] = useState(() => {
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    return { min: today, max: new Date(today.getFullYear(), today.getMonth() + 6, today.getDate()) }
  })
  const [stay, setStay] = useState<DateRange>()
  const [timer, setTimer] = useState(() => {
    // The hours and minutes are the duration: 1 hour 30 minutes.
    const duration = new Date()
    duration.setHours(1, 30, 0, 0)
    return duration
  })
  const [meeting, setMeeting] = useState(() => new Date(limits.min.getTime() + DAY + 10 * HOUR))
  return (
    <ScrollView layout={{ alignSelf: 'stretch' }} contentInsetAdjustmentBehavior="never">
      <ScrollViewContent
        layout={{
          alignItems: 'center',
          paddingTop: insets.top + 16,
          paddingBottom: insets.bottom + 16,
          paddingLeft: insets.left + 16,
          paddingRight: insets.right + 16,
        }}
      >
        <Section
          title="Date range, next 6 months"
          value={stay ? `${stay.startDate.toLocaleDateString('en-US')} – ${stay.endDate.toLocaleDateString('en-US')}` : 'Pick a start and an end date'}
        >
          <DateRangePicker
            startDate={stay?.startDate}
            endDate={stay?.endDate}
            onChange={setStay}
            minimumDate={limits.min}
            maximumDate={limits.max}
            title="Your stay"
            testID="stay"
            locale="en-US"
            layout={Platform.select({ ios: { marginTop: 8, alignSelf: 'stretch' }, android: { marginTop: 8 } })}
          />
        </Section>
        {Platform.OS === 'ios' ? (
          <Section title="Countdown, 5-minute steps" value={`Duration: ${timer.getHours()} h ${timer.getMinutes()} min`}>
            <DatePicker
              value={timer}
              onValueChange={(_, date) => setTimer(date)}
              mode="countdown"
              minuteInterval={5}
              locale="en-US"
              layout={{ marginTop: 8, alignSelf: 'stretch' }}
            />
          </Section>
        ) : (
          <Section
            title="Material 3, date and time"
            value={`Meeting: ${meeting.toLocaleString('en-US', { dateStyle: 'medium', timeStyle: 'short' })}`}
          >
            <DatePicker
              value={meeting}
              onValueChange={(_, date) => setMeeting(date)}
              mode="datetime"
              display="compact"
              design="material"
              minimumDate={limits.min}
              maximumDate={limits.max}
              title="Meeting"
              testID="meeting"
              locale="en-US"
              layout={{ marginTop: 8 }}
            />
          </Section>
        )}
      </ScrollViewContent>
    </ScrollView>
  )
}

export function App() {
  return (
    <NavigationContainer>
      <Tab.Navigator>
        <Tab.Screen name="Home" component={HomeScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'house' }, android: homeIcon }) }} />
        <Tab.Screen name="Explore" component={ExploreScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'safari' }, android: exploreIcon }) }} />
        <Tab.Screen name="Modes" component={ModesScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'clock' }, android: clockIcon }) }} />
        <Tab.Screen name="Tests" component={TestsScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'checkmark.circle' }, android: clockIcon }) }} />
        <Tab.Screen name="Range" component={RangeScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'calendar' }, android: calendarIcon }) }} />
      </Tab.Navigator>
    </NavigationContainer>
  )
}
