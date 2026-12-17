// The Storybook server bundles this file instead of src/index.tsx, so Storybook's JavaScript stays out of the app.
import { registerApp } from 'nitro-ui-renderer'
import { Storybook } from 'storybook-nitroui/device'

registerApp(Storybook)
