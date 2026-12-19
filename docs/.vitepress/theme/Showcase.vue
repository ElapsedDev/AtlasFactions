<script setup>
import { ref } from 'vue'
import { withBase } from 'vitepress'
import hall from '../../assets/showcase/hall.svg'
import dashboard from '../../assets/showcase/dashboard.png'
import territory from '../../assets/showcase/territory.png'
import defense from '../../assets/showcase/defense.png'
import quests from '../../assets/showcase/quests.png'
import levels from '../../assets/showcase/levels.png'
import achievements from '../../assets/gameplay/achievements.png'
import perks from '../../assets/gameplay/perks.png'
import top from '../../assets/showcase/top.png'

const views = [
    { title: 'Faction dashboard', command: 'menu', image: dashboard, caption: 'Ember has one member online and 48 points.' },
    { title: 'Territory map', command: 'map', image: territory, caption: 'Hover over a claim in chat to see who owns it.' },
    { title: 'Wall checks', command: 'defense', image: defense, caption: 'Rowan checked the walls 52 seconds ago.' },
    { title: 'Daily quests', command: 'quests', image: quests, caption: 'One check counts toward the optional Wall watch quest.' },
    { title: 'Faction levels', command: 'levels', image: levels, caption: 'With levels enabled, Outpost unlocks at 100 XP.' },
    { title: 'Achievements', command: 'achievements', image: achievements, caption: 'Rowan earned Sentinels Bronze with ten wall checks.' },
    { title: 'Faction perks', command: 'perks', image: perks, caption: 'At Outpost, Ember can spend its first slot on Watchtower for 20% more check XP.' },
    { title: 'Faction Top', command: 'top', image: top, caption: 'Hover over Ember in chat to see its $300,000 breakdown.' }
]
const selected = ref(views[0])
</script>

<template>
  <section class="showcase" aria-labelledby="showcase-title">
    <div class="selector">
      <img class="hall" :src="hall" alt="" width="1344" height="320" loading="lazy">
      <h2 id="showcase-title">Visual showcase</h2>
      <div class="choices" role="group" aria-label="Choose an in-game screenshot">
        <button v-for="view in views" :key="view.command" type="button"
                :aria-pressed="selected.command === view.command" @click="selected = view">
          {{ view.title }} <code>/f {{ view.command }}</code>
        </button>
      </div>
    </div>
    <figure>
      <a :href="selected.image" target="_blank" rel="noopener" title="Open full-size screenshot in a new tab">
        <img :src="selected.image" :alt="selected.title + ' in Minecraft, open full size in a new tab'"
             width="1080" height="720" loading="lazy">
      </a>
      <figcaption aria-live="polite">{{ selected.caption }}</figcaption>
    </figure>
    <a :href="withBase('/showcase.html')">Follow the patrol <span aria-hidden="true">→</span></a>
  </section>
</template>

<style scoped>
.showcase {
  display: grid;
  grid-template-columns: 1fr 2fr;
  gap: 12px 24px;
  align-items: center;
  background: var(--vp-c-bg-soft);
  border: 1px solid var(--vp-c-divider);
  border-radius: 12px;
  margin-bottom: 36px;
  padding: 20px;
}
img { width: 100%; height: auto; border-radius: 8px; }
h2 { font-size: 24px; font-weight: 680; line-height: 1.3; margin: 18px 0 12px; }
.choices { display: grid; gap: 4px; }
button {
  display: flex;
  justify-content: space-between;
  align-items: center;
  min-height: 44px;
  padding: 0 12px;
  border: 1px solid transparent;
  border-radius: 7px;
  font-size: 15px;
  font-weight: 550;
}
button:hover { border-color: var(--vp-c-border); }
button[aria-pressed="true"] {
  border-color: var(--vp-c-brand-1);
  color: var(--vp-c-brand-1);
  background: var(--vp-c-brand-soft);
}
button:focus-visible { outline: 2px solid var(--vp-c-brand-1); outline-offset: 1px; }
code { font-size: clamp(11px, 3.5vw, 13px); color: var(--vp-c-text-2); }
figure { grid-column: 2; grid-row: 1 / 3; margin: 0; }
figure a { display: block; cursor: zoom-in; }
figcaption { margin-top: 12px; color: var(--vp-c-text-2); font-size: 14px; text-align: center; }
.showcase > a { color: var(--vp-c-brand-1); font-weight: 600; font-size: 15px; justify-self: start; }
.showcase > a:hover { text-decoration: underline; }
@media (max-width: 960px) {
  .showcase { grid-template-columns: 1fr; padding: 16px; gap: 16px; margin-bottom: 28px; }
  .hall { max-height: 112px; object-fit: cover; }
  .choices { grid-template-columns: repeat(4, 1fr); gap: 6px; }
  button { flex-direction: column; justify-content: center; border-color: var(--vp-c-divider); padding: 6px 0; }
  figure { grid-area: auto; }
}
@media (max-width: 600px) {
  .choices { grid-template-columns: repeat(2, 1fr); }
  button { font-size: 14px; }
}
</style>
