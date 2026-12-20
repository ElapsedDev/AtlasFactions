const code = value => '`' + value + '`'
const matches = (source, pattern) => Array.from(source.matchAll(pattern), match => match[1])

export function compare(label, expected, actual) {
    const source = new Set(expected)
    const docs = new Set(actual)
    const missing = [...source].filter(value => !docs.has(value))
    const extra = [...docs].filter(value => !source.has(value))
    if (!source.size || missing.length || extra.length) {
        throw new Error(label + ' mismatch. Missing [' + missing + '], unexpected [' + extra + ']')
    }
}

export function routes(inventory) {
    return inventory.split(/\r?\n/).filter(line => line && !line.startsWith('#')).map(line => {
        const columns = line.split(' | ')
        const [names, node, sender, rank, action, args, policy] = columns
        if (columns.length !== 7 || !['locked', 'always'].includes(policy)) {
            throw new Error('Unrecognized command row ' + line)
        }
        const [path, ...aliases] = names.split(',')
        return { path, aliases, permission: 'factions.' + node, sender, rank, action, args, policy }
    })
}

function table(rows, header, format) {
    const lines = []
    let previous
    for (const row of rows) {
        const name = typeof row === 'string' ? row.replace(/^factions\./, '') : row.path
        const group = ['A–C', 'D–H', 'I–O', 'P–R', 'S–Z'].find(range => name[0].toUpperCase() <= range.at(-1))
        if (previous !== group) {
            lines.push('## ' + group, '', '| ' + header.join(' | ') + ' |', '|' + ' --- |'.repeat(header.length))
            previous = group
        }
        lines.push('| ' + format(row).join(' | ') + ' |')
    }
    return lines.join('\n').replace(/\n## /g, '\n\n## ')
}

// A path may use a parent alias and a subcommand alias in the same invocation.
export function commandPaths(commands) {
    const paths = new Map()
    const roots = commands.filter(route => !route.path.includes(' '))
    for (const root of roots) {
        for (const alias of [root.path, ...root.aliases]) {
            paths.set(alias, root.path)
            for (const child of commands.filter(route => route.path.startsWith(root.path + ' '))) {
                for (const name of [child.path.split(' ')[1], ...child.aliases]) {
                    paths.set(alias + ' ' + name, child.path)
                }
            }
        }
    }
    return paths
}

export function commandTable(commands, guides) {
    return table(commands, ['Command', 'Aliases', 'Args', 'Sender', 'Access'], route => {
        const faction = route.action !== '-'
        const access = [faction ? 'Faction ' + code(route.action) : 'Bukkit ' + code(route.permission)]
        if (route.rank !== '-') access.push((faction ? 'fallback ' : '') + route.rank.toLowerCase())
        if (faction) access.push((route.sender === 'any' ? 'tab + console ' : 'tab ') + code(route.permission))
        if (route.policy === 'always') access.push('**lock exempt**')
        const link = guides.get(route.path)
        if (!link) throw new Error('Add a guide with an example for /f ' + route.path)
        return ['[' + code('/f ' + route.path) + '](' + link + ')', route.aliases.map(code).join(', ') || '—',
            code(route.args), route.sender, access.join(' · ')]
    })
}

export function permissionTable(commands, descriptor, java, direct = new Set(), configured = new Set()) {
    const declared = Object.keys(descriptor)
    const constants = new Set(matches(java, /^\s*[A-Z0-9_]+\("([^"]+)"\)/gm).map(node => 'factions.' + node))
    if (!constants.size || !declared.length) throw new Error('Missing permission declarations')
    const routed = new Set(commands.map(route => route.permission))
    const parents = new Map()
    for (const [parent, entry] of Object.entries(descriptor)) {
        for (const [child, granted] of Object.entries(entry.children ?? {})) {
            if (!granted) throw new Error('Review negative permission inheritance for ' + child)
            if (!parents.has(child)) parents.set(child, [])
            parents.get(child).push(parent)
        }
    }
    const nodes = new Set([...declared, ...constants, ...routed, ...parents.keys(), ...direct, ...configured])
    const sorted = [...nodes].sort((a, b) => a.replace(/^factions\./, '').localeCompare(b.replace(/^factions\./, ''), 'en'))
    return table(sorted, ['Permission', 'Default', 'Granted by', 'Source'], node => {
        const sources = []
        if (descriptor[node]) sources.push('descriptor')
        if (parents.has(node)) sources.push('child')
        if (constants.has(node)) sources.push('enum')
        if (routed.has(node)) sources.push('route')
        if (direct.has(node)) sources.push('direct')
        if (configured.has(node)) sources.push('menu')
        const value = descriptor[node] ? (descriptor[node].default ?? 'implicit') : '—'
        return [code(node), value, parents.get(node)?.map(code).join(', ') || '—', sources.join(', ')]
    })
}

export function placeholders(java) {
    const id = java.match(/getIdentifier\(\)\s*\{\s*return "([^"]+)"/)?.[1]
    const normal = java.indexOf('public String onRequest(')
    const values = java.indexOf('private String resolveFactionValue(')
    if (!id || normal < 0 || values <= normal) throw new Error('Review PlaceholderAPI resolver changes')
    const cases = source => matches(source, /case "([^"]+)":/g)
    const prefixes = matches(java, /placeholder\.startsWith\("([^"]+)"\)/g)
    compare('Placeholder families', ['faction_value_', 'faction_position_', 'faction_top_'], prefixes)
    const single = [...cases(java.slice(normal, values)), ...cases(java.slice(values)).map(name => 'faction_value_' + name),
        ...matches(java, /"(faction_value_[a-z_]+)"\.equals\(placeholder\)/g), 'faction_position_1']
    return [...single.map(name => '%' + id + '_' + name + '%'),
        ...cases(java.slice(0, normal)).map(name => '%rel_' + id + '_' + name + '%')]
}

export function gatewayRoutes(java) {
    const operations = new Set()
    for (const [, method, path] of java.matchAll(/method\.equals\("([A-Z]+)"\)\s*&&\s*path\.(?:equals|matches)\("([^"]+)"\)/g)) {
        operations.add(method + ' ' + path.replace('[a-f0-9-]{36}', '<id>'))
    }
    return operations
}

export function checkGatewayDefaults(java, guide) {
    const defaults = Array.from(java.matchAll(/^ +([a-z-]+)=(.*)$/gm), ([, key, value]) => key + '=' + value)
    const table = guide.split('| Property | Default | Purpose |')[1].split('\n\n')[0]
    const documented = []
    for (const [, properties, values] of table.matchAll(/^\| (`[^|]+) \| ([^|]+) \|/gm)) {
        const names = properties.replaceAll('`', '').split(', ')
        const items = values.replaceAll('`', '').split(', ')
        if (names.length !== items.length) throw new Error('Missing default for ' + properties)
        names.forEach((name, i) => documented.push(name + '=' + (items[i] === 'empty' ? '' : items[i])))
    }
    compare('Gateway defaults', defaults, documented)
}

export function checkExample(example, defaults, path) {
    if (example === null || defaults === null || typeof example !== typeof defaults ||
        Array.isArray(example) !== Array.isArray(defaults)) throw new Error('Wrong type at ' + path)
    if (Array.isArray(example)) {
        // Optional fields such as achievement badges can first appear on a later tier.
        const row = defaults.length && defaults.every(item => item && typeof item === 'object' && !Array.isArray(item))
            ? Object.assign({}, ...defaults) : defaults[0]
        for (const value of example) checkExample(value, row, path + '[]')
    } else if (typeof example === 'object') {
        for (const [key, value] of Object.entries(example)) {
            // Phase durations are server-defined keys. Compare each entry to a bundled phase.
            const expected = path === 'raidtimer-settings.phases' && /^\d+$/.test(key)
                ? Object.values(defaults)[0] : defaults[key]
            const name = path ? path + '.' + key : key
            if (expected === undefined) throw new Error('Unknown configuration key ' + name)
            checkExample(value, expected, name)
        }
    }
}
