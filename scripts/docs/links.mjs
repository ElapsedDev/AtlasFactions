import { existsSync, readFileSync, readdirSync } from 'node:fs'
import { join } from 'node:path'
import { pathToFileURL } from 'node:url'
import { parse } from 'parse5'

const base = '/AtlasFactions/'
const origin = 'https://elapseddev.github.io'
const repository = /^https:\/\/github\.com\/ElapsedDev\/AtlasFactions\/(?:blob|tree|edit)\/main\/([^?#]+)/
const read = file => readFileSync(file, 'utf8')

function pageLinks(html) {
    const ids = new Set()
    const links = new Set()
    function collect(node) {
        for (const { name, value } of node.attrs ?? []) {
            if (name === 'id') ids.add(value)
            if (name === 'href' || name === 'src') links.add(value)
        }
        node.childNodes?.forEach(collect)
    }
    collect(parse(html))
    return { ids, links }
}

export function checkSite(directory) {
    const files = new Set(readdirSync(directory, { recursive: true }).map(path => path.replaceAll('\\', '/')))
    const pages = new Map()
    for (const path of files) {
        if (path.endsWith('.html')) pages.set(path, pageLinks(read(join(directory, path))))
    }
    if (!pages.has('index.html')) throw new Error('Wiki build missing')
    const errors = new Set()
    for (const [path, { links }] of pages) {
        for (const value of links) {
            const target = new URL(value, origin + base + path)
            if (target.origin !== origin) {
                const local = value.match(repository)?.[1]
                if (local && !existsSync(decodeURIComponent(local))) errors.add('Missing repository path ' + local)
                continue
            }
            const relative = decodeURIComponent(target.pathname.slice(base.length))
            const file = target.pathname.endsWith('/') ? relative + 'index.html' : relative
            if (!target.pathname.startsWith(base) || !files.has(file)) {
                errors.add(path + ' links to missing file ' + value)
            } else if (target.hash && pages.has(file) && !pages.get(file).ids.has(decodeURIComponent(target.hash.slice(1)))) {
                errors.add(path + ' links to missing heading ' + value)
            }
        }
    }
    if (errors.size) throw new Error([...errors].join('\n'))
    return pages
}

function checkReadme(pages) {
    const links = read('README.md').matchAll(/\]\(([^)\s]+)\)/g)
    for (const [, href] of links) {
        if (/^https:\/\//.test(href)) continue
        const [file, fragment] = href.split('#')
        if (!existsSync(file)) throw new Error('Missing README link ' + href)
        if (fragment && file.startsWith('docs/')) {
            const page = file.slice(5).replace(/\.md$/, '.html')
            if (!pages.get(page)?.ids.has(fragment)) throw new Error('Missing README heading ' + href)
        }
    }
}

// Preserve shared wiki bookmarks even after the last internal link has changed.
export function checkProgressionBookmarks(pages) {
    for (const [path, fragment] of [
        ['features/faction-progression.html', 'faction-levels-and-quests'],
        ['features/faction-progression.html', 'faction-progression'],
        ['placeholders.html', 'levels-and-quests'],
        ['placeholders.html', 'faction-progression']
    ]) {
        if (!pages.get(path)?.ids.has(fragment)) throw new Error('Missing bookmark ' + path + '#' + fragment)
    }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
    const pages = checkSite('docs/.vitepress/dist')
    checkProgressionBookmarks(pages)
    checkReadme(pages)
    console.log('Checked README and local links, headings and assets in', pages.size, 'HTML pages')
}
