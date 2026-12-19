import { copyFileSync, readFileSync } from 'node:fs'
import { join } from 'node:path'
import { defineConfig } from 'vitepress'

const repository = 'https://github.com/ElapsedDev/AtlasFactions'
const summary = readFileSync(new URL('../SUMMARY.md', import.meta.url), 'utf8')
const sidebar = []
for (const line of summary.split(/\r?\n/)) {
    if (line.startsWith('## ')) {
        sidebar.push({ text: line.slice(3), collapsed: sidebar.length > 0, items: [] })
    }
    const link = line.match(/^\* \[(.+?)\]\((.+?)\.md\)$/)
    if (link) sidebar.at(-1).items.push({ text: link[1], link: '/' + link[2] })
}

export default defineConfig({
    title: 'AtlasFactions',
    description: 'Minecraft factions for players, server owners and developers.',
    base: '/AtlasFactions/',
    appearance: 'dark',
    markdown: { image: { lazyLoading: true } },
    buildEnd({ srcDir, outDir }) {
        const handbook = 'AtlasFactions-Feature-Guide.pdf'
        copyFileSync(join(srcDir, handbook), join(outDir, handbook))
        copyFileSync(join(srcDir, '../node_modules/@fontsource-variable/geist/LICENSE'), join(outDir, 'geist-license.txt'))
    },
    head: [['link', { rel: 'icon', href: '/AtlasFactions/crest.svg' }]],
    lastUpdated: false,
    themeConfig: {
        logo: '/crest.svg',
        nav: [
            { text: 'Showcase', link: '/showcase' },
            { text: 'Play', link: '/players' },
            { text: 'Host', link: '/install' },
            { text: 'Develop', link: '/developers' },
            { text: 'Reference', items: [
                { text: 'Commands', link: '/commands' },
                { text: 'Permissions', link: '/permissions' },
                { text: 'Placeholders', link: '/placeholders' },
                { text: 'AtlasGateway', link: '/gateway' }
            ] }
        ],
        sidebar,
        socialLinks: [{ icon: 'github', link: repository }],
        search: { provider: 'local' },
        editLink: { pattern: repository + '/edit/main/docs/:path', text: 'Edit this page on GitHub' },
        footer: { message: 'AtlasFactions · Community edition · GPL v3' }
    }
})
