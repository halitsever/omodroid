<script setup lang="ts">
import { computed, ref } from "vue";

interface Launcher {
  name: string;
  url: string;
  /** Lowest Android version the maker states. 0 means the page does not say. */
  android: number;
  version: string;
  cost: string;
  free: boolean;
  open: boolean;
  obd: boolean;
  maps: boolean;
  text: string;
}
const play = (id: string) => `https://play.google.com/store/apps/details?id=${id}`;

const LAUNCHERS: Launcher[] = [
  {
    name: "AGAMA Car Launcher",
    url: play("altergames.carlauncher"),
    android: 0,
    version: "not stated",
    cost: "30-day trial, then paid",
    free: false,
    open: false,
    obd: true,
    maps: false,
    text: "Speedometer, music, weather and tire pressure widgets, with an editor for the layout. The most downloaded of the six on Google Play.",
  },
  {
    name: "Car Launcher",
    url: play("com.autolauncher.motorcar.free"),
    android: 0,
    version: "not stated",
    cost: "Free, PRO paid",
    free: true,
    open: false,
    obd: false,
    maps: false,
    text: "GPS speedometer and trip statistics, app folders and themes. Widgets from other apps and the theme editor are in PRO.",
  },
  {
    name: "CarWebGuru",
    url: play("com.softartstudio.carwebguru"),
    android: 0,
    version: "not stated",
    cost: "Free with ads, paid options",
    free: true,
    open: false,
    obd: false,
    maps: false,
    text: "Large speedometers, its own music player, recorded GPS tracks and upright screens. The maker has notes for 8227L units.",
  },
  {
    name: "Car Nebula",
    url: "https://carnebula.com",
    android: 8,
    version: "8.0 or newer, 3 GB RAM",
    cost: "Free, Pro paid",
    free: true,
    open: false,
    obd: true,
    maps: true,
    text: "Offline navigation, resizable widgets and engine data through a separate ELM327 adapter.",
  },
  {
    name: "Femto Car Launcher",
    url: "https://github.com/seijikohara/femto-car-launcher",
    android: 13,
    version: "13 or newer",
    cost: "Free, no ads",
    free: true,
    open: true,
    obd: false,
    maps: false,
    text: "One fixed dashboard with a live map, trip data, weather and music. Installed from an APK file, not from Google Play.",
  },
  {
    name: "Crux",
    url: "https://github.com/nothanks91/Crux",
    android: 4.1,
    version: "4.1 or newer",
    cost: "Free, no ads",
    free: true,
    open: true,
    obd: true,
    maps: true,
    text: "Made with old units in mind: offline maps, engine data and 12 themes. Installed from an APK file on GitHub.",
  },
];

const version = ref(0);
const free = ref(false);
const open = ref(false);
const obd = ref(false);
const maps = ref(false);

const matches = computed(() =>
  LAUNCHERS.filter((l) => (!version.value || l.android <= version.value) && (!free.value || l.free) && (!open.value || l.open) && (!obd.value || l.obd) && (!maps.value || l.maps)),
);
const unknown = computed(() => version.value > 0 && matches.value.some((l) => !l.android));
</script>

<template>
  <section class="launchers" aria-label="Find an Android car launcher">
    <label class="field">
      Android version of the unit
      <select v-model.number="version">
        <option :value="0">I am not sure</option>
        <option :value="4.4">4.1 to 4.4</option>
        <option :value="7">5 to 7</option>
        <option :value="12">8 to 12</option>
        <option :value="17">13 or newer</option>
      </select>
    </label>
    <div class="needs" role="group" aria-label="What it has to do">
      <label :class="{ on: free }"><input v-model="free" type="checkbox" />Free to keep</label>
      <label :class="{ on: open }"><input v-model="open" type="checkbox" />Open source</label>
      <label :class="{ on: obd }"><input v-model="obd" type="checkbox" />Engine data (OBD)</label>
      <label :class="{ on: maps }"><input v-model="maps" type="checkbox" />Offline maps built in</label>
    </div>
    <p class="count" aria-live="polite">{{ matches.length ? `${matches.length} of ${LAUNCHERS.length} fit` : "None of the six fits all of this. Clear one of the boxes." }}</p>
    <ul>
      <li v-for="l in matches" :key="l.name">
        <a :href="l.url" rel="noopener">{{ l.name }}</a>
        <span class="facts">{{ l.cost }}. Android: {{ l.version }}.</span>
        <span>{{ l.text }}</span>
      </li>
    </ul>
    <p v-if="unknown" class="note">Where the version is not stated, Google Play on the unit shows whether the app installs.</p>
  </section>
</template>

<style scoped>
.launchers {
  margin: 28px 0;
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 18px;
  background: var(--panel);
}
.field {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 14px;
  margin-bottom: 14px;
  font-weight: 500;
}
select {
  height: 42px;
  padding: 0 12px;
  border: 1px solid var(--outline);
  border-radius: 10px;
  background: var(--panel);
  color: var(--ink);
  font: inherit;
  font-size: 16px;
  font-weight: 400;
}
select:focus-visible {
  outline: 2px solid var(--ink);
  outline-offset: 2px;
}
.needs label {
  position: relative;
  display: inline-block;
  margin: 0 8px 8px 0;
  padding: 8px 15px;
  border: 1px solid var(--outline);
  border-radius: 999px;
  font-size: 15px;
  cursor: pointer;
}
.needs label:hover {
  border-color: var(--ink);
}
.needs label.on {
  border-color: var(--cyan);
  background: var(--cyan);
  color: #03141a;
}
.needs label:focus-within {
  outline: 2px solid var(--ink);
  outline-offset: 2px;
}
.needs input {
  position: absolute;
  opacity: 0;
}
.doc .launchers .count {
  margin: 10px 0 4px;
  color: var(--ink);
  font-size: 1rem;
  font-weight: 500;
}
.launchers ul {
  margin: 0;
  padding: 0;
  list-style: none;
}
.launchers li {
  margin: 0;
  padding: 13px 0;
  border-top: 1px solid var(--line);
}
.launchers li a {
  font-weight: 500;
}
.launchers li span {
  display: block;
}
.launchers .facts {
  color: var(--ink);
}
.doc .launchers .note {
  margin: 10px 0 0;
  color: var(--dim);
  font-size: 14px;
}
</style>
