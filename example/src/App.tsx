import { useMemo, useState } from 'react'
import { DatePicker } from 'nitro-ui-date-picker'
import { Platform } from 'nitro-ui-core'
import { isLiquidGlassSupported, LiquidGlassView } from 'nitro-ui-glass'
import { Linking } from 'nitro-links'
import { createBottomTabNavigator, NavigationContainer } from 'nitro-ui-navigation'
import { Image, TapGestureRecognizer, Text, useColorScheme, View } from 'nitro-ui-renderer'
import exploreIcon from './assets/icons/explore.svg'
import homeIcon from './assets/icons/home.svg'
import logo from './assets/logo.svg'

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
        onChange={setDate}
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
        onChange={setDelivery}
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

export function App() {
  return (
    <NavigationContainer>
      <Tab.Navigator>
        <Tab.Screen name="Home" component={HomeScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'house' }, android: homeIcon }) }} />
        <Tab.Screen name="Explore" component={ExploreScreen} options={{ tabBarIcon: Platform.select({ ios: { sfSymbol: 'safari' }, android: exploreIcon }) }} />
      </Tab.Navigator>
    </NavigationContainer>
  )
}
