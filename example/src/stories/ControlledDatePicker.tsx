import { useEffect, useState } from 'react'
import { DatePicker, type DatePickerProps } from 'nitro-ui-date-picker'
import { Platform } from 'nitro-ui-core'
import { usePreviewEnvironment } from 'storybook-nitroui-containers'

/** Keeps the picked date in state, and follows `value` when it changes in Storybook's Controls. */
export function ControlledDatePicker({ value, onValueChange, ...props }: DatePickerProps) {
  const [date, setDate] = useState(value)
  const { colorScheme } = usePreviewEnvironment()
  const time = value.getTime()
  // On iOS the default display is the compact one.
  const isCompact = props.display === 'compact' || (props.display === 'default' && Platform.OS === 'ios')
  useEffect(() => setDate(new Date(time)), [time])
  return (
    <DatePicker
      {...props}
      // On Android the picker follows the app's theme, not the color scheme picked in Storybook.
      themeVariant={props.themeVariant ?? colorScheme}
      value={date}
      onValueChange={(event, date) => {
        setDate(date)
        onValueChange?.(event, date)
      }}
      // The compact display is as wide as its text. The others fill the story.
      layout={{ alignSelf: isCompact ? 'center' : 'stretch' }}
    />
  )
}
