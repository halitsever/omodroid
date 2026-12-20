<script setup lang="ts">
import { withBase } from "vitepress";
import CarHero from "./CarHero.vue";
import TitleBlock from "./TitleBlock.vue";
import { downloadUrl, repoUrl } from "./sheet";

const apps = [
  {
    name: "App tray",
    does: "A floating button over every screen. It opens the home screen, lists the apps you installed yourself, opens and closes them, and removes one after a long press.",
    state: "Prototype, used on one unit",
  },
  {
    name: "Wallpaper",
    does: "Puts a picture from the unit's files behind the Chery home screen, cut to the screen and dimmed if the icons need contrast.",
    state: "Experimental: its one-time setup has not been tried on a unit yet",
  },
];
</script>

<template>
  <section class="hero">
    <h1>Open source apps for the Omoda 5 head unit</h1>
    <div>
      <p class="lede">
        Omodroid builds apps, and later a launcher and an overlay, for the Omoda 5 (2023) infotainment screen. Two apps from the research install today, from a computer over Wi-Fi.
      </p>
      <div class="actions">
        <a class="btn primary" :href="downloadUrl">
          <svg viewBox="0 0 16 16" width="16" height="16" aria-hidden="true">
            <path d="M8 1.5v9M4 7l4 4 4-4M2.5 14.5h11" fill="none" stroke="currentColor" stroke-width="1.6" />
          </svg>
          Download omodroid-apps.zip
        </a>
        <a class="btn" :href="withBase('/install')">Read the install guide</a>
      </div>
      <p class="fine">Unofficial and at your own risk. Installers for Windows, macOS and Linux.</p>
    </div>
  </section>

  <CarHero />

  <TitleBlock :sheet="1" />

  <div class="body">
    <section>
      <h2>What you can install today</h2>
      <p>Both apps show their text in the unit's language, in the fourteen languages Chery's own apps ship.</p>
      <table class="bom">
        <thead>
          <tr>
            <th scope="col">App</th>
            <th scope="col">What it does</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="app in apps" :key="app.name">
            <td>{{ app.name }}</td>
            <td>
              {{ app.does }} <em>{{ app.state }}.</em>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <section>
      <h2>How the install works</h2>
      <ol>
        <li>Download the package and Google's Platform-Tools to a Windows, macOS or Linux computer.</li>
        <li>Put the head unit and the computer on the same Wi-Fi, such as your phone's hotspot.</li>
        <li>Run the installer and answer its questions. It talks to the unit over ADB, Android's debug connection, which the unit already has open.</li>
      </ol>
      <p>
        The <a :href="withBase('/install')">install guide</a> covers each step, the wallpaper setup and how to remove everything. It is also in
        <a :href="withBase('/tr/install')" lang="tr">Türkçe</a>.
      </p>
    </section>

    <section>
      <h2>What is still planned</h2>
      <p>
        The launcher itself, a home screen for the Omoda 5 (2023) unit, has no code yet. The apps above come out of the research toward it, kept in the repository's
        <a :href="repoUrl + '/tree/main/research'">research notes</a>.
      </p>
      <p>
        If you are new to the category, the explainer on <a :href="withBase('/android-car-launcher')">what an Android car launcher is</a> covers launchers and overlays on head
        units in general, and the <a :href="withBase('/omoda-5-launcher')">Omoda 5 launcher page</a> collects what Chery's documents say about the screen.
      </p>
    </section>

    <section>
      <h2>Follow the project</h2>
      <p>
        Watch or star the <a :href="repoUrl">repository</a> to hear about new releases. Questions, ideas and problems with the apps go to the
        <a :href="repoUrl + '/issues'">issue tracker</a>. The <a :href="withBase('/status')">project status page</a> explains how to open a useful issue and send a pull request.
      </p>
    </section>

    <section class="disclaimer">
      <h2>Not affiliated with Chery or Omoda</h2>
      <p>
        Omodroid is an independent open source project by Halit Sever. It is not affiliated with, endorsed by or sponsored by Chery or Omoda. The model name is used only to say
        which head unit the project is for. The car at the top of this page is drawn by the project from published dimensions.
      </p>
    </section>
  </div>
</template>
