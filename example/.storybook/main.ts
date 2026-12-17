import type { StorybookConfig } from 'storybook-nitroui'

const config: StorybookConfig = {
  stories: ['../src/**/*.stories.tsx'],
  framework: { name: 'storybook-nitroui', options: {} },
}

export default config
