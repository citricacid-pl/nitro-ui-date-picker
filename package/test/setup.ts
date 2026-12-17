// Replaces the parts that need a native runtime. `registerView`, the prop setters and the color parser are NitroUI's own.
import { mock } from 'bun:test'
import { processColor } from '../node_modules/nitro-ui-renderer/src/ColorValue'
import { registerView } from '../node_modules/nitro-ui-renderer/src/ViewRegistry'

mock.module('nitro-ui-renderer', () => ({ processColor, registerView, viewPropsSetters: {} }))
mock.module('../src/specs/NativeDatePickerView.nitro', () => ({ NativeDatePickerView: class {} }))
Object.assign(globalThis, { IS_REACT_ACT_ENVIRONMENT: true })
