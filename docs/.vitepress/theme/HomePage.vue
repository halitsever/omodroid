<script setup lang="ts">
import { withBase } from "vitepress";
import CarHero from "./CarHero.vue";
import Glyph from "./Glyph.vue";
import Tile from "./Tile.vue";
import { downloadUrl, pages, repoUrl } from "./site";

const tiles = [
  { label: "Download", glyph: "download", tone: "orange", href: downloadUrl },
  { label: "App tray", glyph: "tray", tone: "steel", href: "#app-tray" },
  { label: "Wallpaper", glyph: "wallpaper", tone: "sky", href: "#wallpaper" },
  ...pages.map((p) => ({ label: p.label, glyph: p.glyph, tone: p.tone, href: withBase(p.link) })),
];
</script>

<template>
  <section id="start" class="start" aria-labelledby="home-title">
    <div class="home-head">
      <div>
        <h1 id="home-title">Open source apps for the Omoda 5 head unit</h1>
        <p class="lede">An app tray and a wallpaper app for the 2023 screen, installed from your computer over Wi&#8209;Fi. They look like Chery's own launcher, so they fit in.</p>
      </div>
      <a class="accent" :href="downloadUrl"><Glyph name="download" />Download omodroid-apps.zip</a>
    </div>

    <div class="home-grid">
      <CarHero />
      <nav class="tiles" aria-label="Pages">
        <Tile v-for="t in tiles" :key="t.label" :href="t.href" :label="t.label" :glyph="t.glyph" :tone="t.tone" />
      </nav>
    </div>

    <p class="pager">
      <a href="#start" class="on"><span class="sr">Home screen</span></a>
      <a href="#details"><span class="sr">Details</span></a>
    </p>
  </section>

  <div id="details" class="details">
    <section class="panel">
      <h2>What you can install today</h2>
      <article id="app-tray" class="app-item">
        <span class="tile-icon steel"><Glyph name="tray" /></span>
        <div>
          <h3>App tray</h3>
          <p>A floating button over every screen. It opens the home screen, lists the apps you installed yourself, opens and closes them, and removes one after a long press.</p>
          <p class="state">Prototype, used on one unit.</p>
        </div>
      </article>
      <article id="wallpaper" class="app-item">
        <span class="tile-icon sky"><Glyph name="wallpaper" /></span>
        <div>
          <h3>Wallpaper</h3>
          <p>Puts a picture from the unit's files behind the Chery home screen, cut to the screen and dimmed if the icons need contrast.</p>
          <p class="state">Experimental. Its one-time setup has not been tried on a unit yet.</p>
        </div>
      </article>
      <p class="note">Both show their text in the unit's language, in the fourteen languages Chery's own apps ship.</p>
    </section>

    <section class="panel">
      <h2>How the install works</h2>
      <ol class="steps">
        <li>Download the package and Google's Platform-Tools to a Windows, macOS or Linux computer.</li>
        <li>Put the head unit and the computer on the same Wi-Fi, such as your phone's hotspot.</li>
        <li>Run the installer and answer its questions. It talks to the unit over ADB, Android's debug connection, which the unit already has open.</li>
      </ol>
      <p>
        The <a :href="withBase('/install')">install guide</a> covers each step, the wallpaper setup and how to remove everything. It is also in
        <a :href="withBase('/tr/install')" lang="tr">Türkçe</a>.
      </p>
    </section>

    <section class="panel">
      <h2>What is still planned</h2>
      <p>
        The launcher itself, a home screen of our own for the Omoda 5 (2023) unit, has no code yet. The apps above come out of the research toward it, kept in the repository's
        <a :href="repoUrl + '/tree/main/research'">research notes</a>.
      </p>
      <p>
        New to the topic? <a :href="withBase('/android-car-launcher')">The Android car launcher guide</a> compares six launchers and explains overlays on head units, and the
        <a :href="withBase('/omoda-5-launcher')">Omoda 5 screen page</a> collects what Chery's documents say about this one.
      </p>
    </section>

    <section class="panel">
      <h2>Follow the project</h2>
      <p>
        Watch or star the <a :href="repoUrl">repository</a> to hear about new releases. Questions, ideas and problems with the apps go to the
        <a :href="repoUrl + '/issues'">issue tracker</a>. The <a :href="withBase('/status')">project status page</a> explains how to open a useful issue and send a pull request.
      </p>
    </section>
  </div>
</template>
