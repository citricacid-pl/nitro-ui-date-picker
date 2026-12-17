import type { Meta, StoryObj } from 'storybook-nitroui'
import { ControlledDatePicker } from './ControlledDatePicker'
import { argTypes, baseArgs, VALUE } from './meta'

const meta = {
  title: 'DatePicker/Options',
  component: ControlledDatePicker,
  args: baseArgs,
  argTypes,
} satisfies Meta<typeof ControlledDatePicker>

export default meta
type Story = StoryObj<typeof meta>

/** Only March 5 to March 25, 2026 can be picked. */
export const Limits: Story = {
  args: { display: 'inline', minimumDate: new Date(2026, 2, 5), maximumDate: new Date(2026, 2, 25, 23, 59) },
}
export const MinuteInterval: Story = {
  args: { mode: 'time', display: 'spinner', value: new Date(2026, 2, 10, 9, 45), minuteInterval: 15 },
}
export const Polish: Story = { args: { display: 'inline', locale: 'pl-PL' } }
export const TokyoTime: Story = { args: { mode: 'datetime', display: 'compact', timeZoneName: 'Asia/Tokyo' } }
export const Disabled: Story = { args: { display: 'inline', disabled: true } }
/** iOS only: on Android the app theme's accent color applies. */
export const AccentColor: Story = { args: { display: 'inline', accentColor: '#d9480f' } }
export const TextColor: Story = { args: { display: 'spinner', textColor: '#d9480f' } }
export const DarkTheme: Story = { args: { display: 'compact', themeVariant: 'dark' } }
/** iOS only: the hours and minutes of `value` are the duration. Android shows nothing. */
export const Countdown: Story = {
  args: { mode: 'countdown', value: new Date(VALUE.getFullYear(), 0, 1, 1, 30), minuteInterval: 5 },
}
/** Android only: the title, the buttons and the first day of the week of the dialog. */
export const DialogOptions: Story = {
  args: {
    display: 'compact',
    title: 'Delivery date',
    firstDayOfWeek: 1,
    positiveButton: { label: 'Save' },
    negativeButton: { label: 'Close' },
    neutralButton: { label: 'Clear', textColor: 'gray' },
  },
}
