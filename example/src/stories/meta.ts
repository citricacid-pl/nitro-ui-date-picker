import { fn } from 'storybook/test'

/** Fixed, so that a story looks the same on any day. */
export const VALUE = new Date(2026, 2, 10, 9, 40)

export const baseArgs = { value: VALUE, locale: 'en-US', onValueChange: fn(), onDismiss: fn() }

// The color control needs a string, and docgen reports NitroUI's `ColorValue` as another type.
export const color = { control: 'color', type: 'string' } as const
const dates = { control: 'date' } as const

export const argTypes = {
  value: dates,
  minimumDate: dates,
  maximumDate: dates,
  mode: { control: 'select', options: ['date', 'time', 'datetime', 'countdown'] },
  display: { control: 'select', options: ['default', 'compact', 'inline', 'spinner'] },
  design: { control: 'inline-radio', options: ['default', 'material'] },
  themeVariant: { control: 'inline-radio', options: [undefined, 'light', 'dark'] },
  minuteInterval: { control: 'select', options: [1, 2, 3, 5, 10, 15, 20, 30] },
  accentColor: color,
  textColor: color,
} as const
