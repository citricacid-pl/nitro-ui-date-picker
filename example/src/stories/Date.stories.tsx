import type { Meta, StoryObj } from 'storybook-nitroui'
import { ControlledDatePicker } from './ControlledDatePicker'
import { argTypes, baseArgs } from './meta'

const meta = {
  title: 'DatePicker/Date',
  component: ControlledDatePicker,
  args: { ...baseArgs, mode: 'date' },
  argTypes,
} satisfies Meta<typeof ControlledDatePicker>

export default meta
type Story = StoryObj<typeof meta>

export const Default: Story = { args: { display: 'default' } }
export const Compact: Story = { args: { display: 'compact' } }
export const Inline: Story = { args: { display: 'inline' } }
export const Spinner: Story = { args: { display: 'spinner' } }
/** Android only: `compact` opens the Material 3 dialogs. On iOS it looks like `Compact`. */
export const Material: Story = { args: { display: 'compact', design: 'material' } }
