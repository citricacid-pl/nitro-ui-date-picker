import type { DatePickerEventType } from './DatePickerEventType'

/** Something the user did in the picker. */
export interface NativeDatePickerEvent {
  type: DatePickerEventType
  /** The picker's value after the event, in milliseconds since the Unix epoch. */
  timestamp: number
  /** Offset of the picker's time zone from UTC at {@link timestamp}, in minutes. */
  utcOffset: number
}
