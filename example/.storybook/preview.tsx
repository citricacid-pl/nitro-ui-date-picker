import { View } from 'nitro-ui-renderer'
import type { Preview } from 'storybook-nitroui'

const preview: Preview = {
  decorators: [
    (Story) => (
      <View layout={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: 16 }}>
        <Story />
      </View>
    ),
  ],
}

export default preview
