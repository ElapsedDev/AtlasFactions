import { parse } from 'yaml'
import { checkExample, commandPaths } from './inventory.mjs'

const inventory = /<!-- inventory -->[\s\S]*?<!-- end inventory -->/

// Validate authored text independently of tables that may still contain retired routes.
export function inventoryPage(source, file) {
    if (!inventory.test(source) || source.match(/<!-- (?:end )?inventory -->/g).length !== 2) {
        throw new Error('Expected one pair of inventory markers in ' + file)
    }
    return {
        authored: source.replace(inventory, ''),
        render: table => source.replace(inventory, () => '<!-- inventory -->\n\n' + table + '\n\n<!-- end inventory -->')
    }
}

export function commandExamples(commands) {
    const paths = commandPaths(commands)
    const routes = new Map(commands.map(route => [route.path, route]))

    function resolve(example) {
        const words = example.toLowerCase().trim().split(/\s+/)
        let length = 1
        let route = routes.get(paths.get(words[0]))
        if (!route) throw new Error('Unknown command /f ' + example)
        while (length < words.length) {
            const child = paths.get(words.slice(0, length + 1).join(' '))
            if (!child) break
            route = routes.get(child)
            length++
        }
        const [min, max] = route.args.split('..')
        const count = words.length - length
        if (count < Number(min) || (max !== '*' && count > Number(max))) {
            throw new Error('Check subcommand or arguments in /f ' + example +
                ' (expected ' + route.args + ' for /f ' + route.path + ')')
        }
        return route
    }

    return source => {
        const found = new Set()
        let permissionColumn = false
        for (const line of source.split('\n')) {
            const cells = line.trimStart().startsWith('|') ? line.split('|').map(cell => cell.trim()) : []
            if (!cells.length) permissionColumn = false
            if (cells[1] === 'Command') permissionColumn = /^(?:Bukkit )?permission$/i.test(cells[2])
            for (const match of line.matchAll(/`\/f(?:actions)? +([^`\n]+)`/gi)) {
                const route = resolve(match[1])
                found.add(route.path)
                if (!cells[1]?.includes(match[0])) continue
                const node = '`' + route.permission + '`'
                const description = cells[2] ?? ''
                if (!permissionColumn && !/`factions\.(?!yml`|json`)/.test(description)) continue
                const correct = permissionColumn ? description === node : description.includes(node)
                if (!correct) throw new Error('Expected ' + route.permission + ' for /f ' + route.path)
            }
        }
        return found
    }
}

export function checkYaml(text, resources) {
    const header = text.match(/^# ([\w-]+\.yml)(?: > ([\w.-]+))?\n/)
    if (!header || !Object.hasOwn(resources, header[1])) {
        throw new Error('Label YAML with the source file, e.g. # menus.yml')
    }
    const [, file, path = ''] = header
    let defaults = resources[file]
    if (path) {
        for (const key of path.split('.')) {
            if (!defaults || !Object.hasOwn(defaults, key)) throw new Error('Unknown path in ' + file + ' > ' + path)
            defaults = defaults[key]
        }
    }
    checkExample(parse(text), defaults, path)
}
