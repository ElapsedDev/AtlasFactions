<script setup>
import { withBase } from 'vitepress'
import Showcase from './Showcase.vue'
import landscape from '../../assets/frontier.svg'

const guides = [
    ['Players', 'Start a faction', 'Invite a friend, claim your first chunk and set a home.', 'players',
        'M3 1h2v2h9v2h7v11h-8v-2H5v9H3zM5 5v7h9v2h5V7h-7V5z'],
    ['Server owners', 'Configure your server', 'Tune gameplay, manage permissions and customize menus.', 'configuration',
        'M2 2h20v9H2zm2 2v5h16V4zm2 1h3v3H6zM2 13h20v9H2zm2 2v5h16v-5zm2 1h3v3H6z'],
    ['Developers', 'Build an integration', 'Read faction data, subscribe to events or write a Bukkit addon.', 'developers',
        'M7 5H5v2H3v2H1v6h2v2h2v2h2v-4H5v-2H3v-2h2V9h2zm10 0h2v2h2v2h2v6h-2v2h-2v2h-2v-4h2v-2h2v-2h-2V9h-2zM13 2h2v6h-1v5h-1v5h-1v4H9v-6h1v-5h1V6h2z']
]
const references = [
    ['Commands', 'commands'], ['Permissions', 'permissions'], ['Placeholders', 'placeholders'],
    ['AtlasGateway', 'gateway'], ['Webhooks', 'gateway#discord-and-developer-notifications'],
    ['Troubleshooting', 'troubleshooting']
]

function link(path) {
    return withBase('/' + path.replace(/(^[^#]+)/, '$1.html'))
}
</script>

<template>
  <main class="handbook">
    <header class="cover">
      <h1>Atlas<span>Factions</span></h1>
      <p>Claim territory, defend your base and compete for Faction Top
        with a free, open-source Minecraft plugin.</p>
      <div class="actions">
        <a class="primary" :href="link('install')">
          Install plugin
          <svg viewBox="0 0 20 20" aria-hidden="true"><path d="M3 10h14m-6-6 6 6-6 6"/></svg>
        </a>
        <a :href="link('features')">
          <svg viewBox="0 0 20 20" aria-hidden="true"><path d="M2 3q5-1 8 1 3-2 8-1v13q-5-1-8 1-3-2-8-1zM10 4v13"/></svg>
          Explore features
        </a>
      </div>
      <img :src="landscape" alt="" width="480" height="112">
    </header>
    <div class="guides">
      <a v-for="[group, title, intro, path, icon] in guides" :key="path" :href="link(path)">
        <span class="kicker">
          <svg viewBox="0 0 24 24" fill="currentColor" fill-rule="evenodd" aria-hidden="true">
            <path :d="icon" />
          </svg>{{ group }}
        </span>
        <h2>{{ title }} <span aria-hidden="true">→</span></h2>
        <p>{{ intro }}</p>
      </a>
    </div>
    <Showcase />
    <nav class="references" aria-label="Quick reference">
      <h2>Quick reference</h2>
      <a v-for="[title, path] in references" :key="path" :href="link(path)">{{ title }}</a>
    </nav>
  </main>
</template>
