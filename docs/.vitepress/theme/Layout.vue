<script setup lang="ts">
import { computed } from "vue";
import { Content, useData, withBase } from "vitepress";
import Glyph from "./Glyph.vue";
import HomePage from "./HomePage.vue";
import Tile from "./Tile.vue";
import { blogLink, pages, repoUrl, translated } from "./site";

const { frontmatter, page } = useData();

const isHome = computed(() => frontmatter.value.layout === "home");
const turkish = computed(() => frontmatter.value.lang === "tr");
const path = computed(() => "/" + page.value.relativePath.replace(/(index)?\.md$/, ""));
const inBlog = computed(() => path.value.startsWith(blogLink));
const here = (link: string) => (link === blogLink ? inBlog.value : path.value === link || path.value === "/tr" + link);

/** The same page in the other language, where one exists. */
const other = computed(() => {
  const name = path.value.replace(/^\/(tr\/)?/, "");
  if (!translated.includes(name)) return undefined;
  return turkish.value ? { href: withBase("/" + name), label: "English", lang: "en" } : { href: withBase("/tr/" + name), label: "Türkçe", lang: "tr" };
});

const more = computed(() =>
  pages
    .filter((p) => !here(p.link))
    .map((p) => ({
      ...p,
      href: withBase(turkish.value && translated.includes(p.link.slice(1)) ? "/tr" + p.link : p.link),
      label: turkish.value ? p.labelTr : p.label,
    })),
);

const closeTo = computed(() => withBase(inBlog.value && path.value !== blogLink ? blogLink : "/"));
</script>

<template>
  <a class="skip" href="#content">{{ turkish ? "İçeriğe geç" : "Skip to content" }}</a>

  <svg class="waves" viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">
    <defs>
      <linearGradient id="wave-a" x1="0" y1="0" x2="1" y2="0.3">
        <stop offset="0" stop-color="#1b3d8f" stop-opacity="0" />
        <stop offset="0.45" stop-color="#1d4fb8" stop-opacity="0.55" />
        <stop offset="1" stop-color="#0f2560" stop-opacity="0.1" />
      </linearGradient>
      <linearGradient id="wave-b" x1="0" y1="0" x2="1" y2="0">
        <stop offset="0" stop-color="#3a7bff" stop-opacity="0" />
        <stop offset="0.55" stop-color="#5aa2ff" stop-opacity="0.5" />
        <stop offset="1" stop-color="#3a7bff" stop-opacity="0" />
      </linearGradient>
    </defs>
    <path d="M0 560C300 420 560 700 900 560S1400 330 1600 420V900H0Z" fill="url(#wave-a)" />
    <path d="M0 700C360 600 640 820 1020 700S1460 560 1600 610V900H0Z" fill="#0a1430" fill-opacity="0.75" />
    <path d="M-20 545C300 405 560 685 900 545S1400 315 1620 405" fill="none" stroke="url(#wave-b)" stroke-width="2" />
  </svg>

  <nav class="bar" :aria-label="turkish ? 'Ana menü' : 'Main'">
    <img class="brand" :src="withBase('/logo.svg')" width="60" height="60" alt="omodroid" />
    <a
      class="round"
      :href="withBase(turkish ? '/tr/install' : '/install')"
      :title="turkish ? 'Kurulum rehberi' : 'Install guide'"
      :aria-current="here('/install') ? 'page' : undefined"
    >
      <Glyph name="download" />
      <span class="sr">{{ turkish ? "Kurulum rehberi" : "Install guide" }}</span>
    </a>
    <a class="round" :href="withBase(blogLink)" title="Blog" :aria-current="inBlog ? 'page' : undefined">
      <Glyph name="blog" />
      <span class="sr">Blog</span>
    </a>
    <a class="round" :href="repoUrl" title="GitHub">
      <Glyph name="github" />
      <span class="sr">GitHub</span>
    </a>
    <span class="spacer"></span>
    <a class="round home" :href="withBase('/')" :title="turkish ? 'Ana ekran' : 'Home'" :aria-current="isHome ? 'page' : undefined">
      <Glyph name="home" />
      <span class="sr">{{ turkish ? "Ana ekran" : "Home" }}</span>
    </a>
  </nav>

  <div class="screen">
    <div class="statusbar">
      <p v-if="turkish" class="notice" role="note" lang="tr">
        <strong>Resmi olmayan prototip.</strong> Şimdiye kadar yalnızca uygulama tepsisi bir ünitede çalıştı. Kurulum sizin sorumluluğunuzda.
      </p>
      <p v-else class="notice" role="note"><strong>Unofficial prototype.</strong> Only the app tray has run on a head unit so far. Install at your own risk.</p>
      <a v-if="other" class="lang" :href="other.href" :hreflang="other.lang" :lang="other.lang">{{ other.label }}</a>
    </div>

    <main id="content">
      <article v-if="page.isNotFound" class="app">
        <div class="doc">
          <h1>Page not found</h1>
          <p>This address does not match any page on the site.</p>
          <p><a :href="withBase('/')">Go to the home screen</a></p>
        </div>
      </article>
      <HomePage v-else-if="isHome" />
      <article v-else class="app">
        <a class="close" :href="closeTo">{{ turkish ? "Kapat" : "Close" }}</a>
        <Content class="doc" />
        <nav class="more" :aria-label="turkish ? 'Diğer sayfalar' : 'More pages'">
          <h2>{{ turkish ? "Diğer sayfalar" : "More pages" }}</h2>
          <div class="tiles small">
            <Tile v-for="p in more" :key="p.link" :href="p.href" :label="p.label" :glyph="p.glyph" :tone="p.tone" />
          </div>
        </nav>
      </article>
    </main>

    <footer class="foot">
      <p>
        Omodroid is an independent open source project by Halit Sever. It is not affiliated with, endorsed by or sponsored by Chery or Omoda. The model name appears only to say
        which head unit the project is for. The tiles on this site are drawn by the project and only borrow the launcher's style.
      </p>
      <p>
        The 3D car is <a href="https://sketchfab.com/3d-models/chery-omoda-5-elegance-s-a66a5125e7e24aeb84b01ac829719f57">"CHERY OMODA С5 Elegance S"</a> by
        <a href="https://sketchfab.com/DR1KING100K">DR1KING100K</a>, licensed under <a href="https://creativecommons.org/licenses/by/4.0/">CC BY 4.0</a>. The site simplifies and
        compresses it, and paints it with its own materials.
      </p>
      <p>The code is released under the <a :href="repoUrl + '/blob/main/LICENSE'">MIT License</a>. Source and issues on <a :href="repoUrl">GitHub</a>.</p>
    </footer>
  </div>
</template>
