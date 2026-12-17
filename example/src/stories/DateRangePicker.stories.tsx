import { useState } from 'react'
import { DateRangePicker, type DateRange, type DateRangePickerProps } from 'nitro-ui-date-picker'
import { Platform } from 'nitro-ui-core'
import { fn } from 'storybook/test'
import type { Meta, StoryObj } from 'storybook-nitroui'
import { color } from './meta'

function ControlledDateRangePicker({ startDate, endDate, onChange, ...props }: DateRangePickerProps) {
  const [range, setRange] = useState<Partial<DateRange>>({ startDate: startDate ?? undefined, endDate: endDate ?? undefined })
  return (
    <DateRangePicker
      {...props}
      startDate={range.startDate}
      endDate={range.endDate}
      onChange={(range) => {
        setRange(range)
        onChange?.(range)
      }}
      // A calendar on iOS, a button on Android.
      layout={{ alignSelf: Platform.OS === 'ios' ? 'stretch' : 'center' }}
    />
  )
}

const meta = {
  title: 'DateRangePicker',
  component: ControlledDateRangePicker,
  args: { locale: 'en-US', onChange: fn(), onDismiss: fn() },
  argTypes: {
    minimumDate: { control: 'date' },
    maximumDate: { control: 'date' },
    accentColor: color,
    themeVariant: { control: 'inline-radio', options: [undefined, 'light', 'dark'] },
    // The picker keeps its own range after the first render, so these have no effect in Controls.
    startDate: { control: false },
    endDate: { control: false },
  },
} satisfies Meta<typeof ControlledDateRangePicker>

export default meta
type Story = StoryObj<typeof meta>

export const Empty: Story = {}
export const Selected: Story = { args: { startDate: new Date(2026, 2, 10), endDate: new Date(2026, 2, 14), title: 'Your stay' } }
export const Limits: Story = {
  args: { ...Selected.args, minimumDate: new Date(2026, 2, 5), maximumDate: new Date(2026, 2, 25) },
}
export const Disabled: Story = { args: { ...Selected.args, disabled: true } }
