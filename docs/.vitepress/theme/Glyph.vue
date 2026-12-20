<script setup lang="ts">
import { computed } from "vue";

const props = defineProps<{ name: string }>();

/** A rounded rectangle as path data, so every glyph is a list of paths. */
const box = (x: number, y: number, w: number, h: number, r: number) =>
  `M${x + r} ${y}h${w - 2 * r}a${r} ${r} 0 0 1 ${r} ${r}v${h - 2 * r}a${r} ${r} 0 0 1-${r} ${r}h-${w - 2 * r}a${r} ${r} 0 0 1-${r}-${r}v-${h - 2 * r}a${r} ${r} 0 0 1 ${r}-${r}z`;

const strokes: Record<string, string[]> = {
  download: ["M12 3.5v11", "M7 10l5 5 5-5", "M4 15.5v2.5a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2.5"],
  guide: ["M12 6.6C10.2 5.2 7.8 4.6 4 4.8v13.4c3.8-.2 6.2.4 8 1.8 1.8-1.4 4.2-2 8-1.8V4.8c-3.8-.2-6.2.4-8 1.8z", "M12 6.6V20"],
  tray: [box(4, 4, 6.5, 6.5, 1.8), box(13.5, 4, 6.5, 6.5, 1.8), box(4, 13.5, 6.5, 6.5, 1.8), box(13.5, 13.5, 6.5, 6.5, 1.8)],
  wallpaper: [box(3, 4.5, 18, 15, 2.5), "M3.5 16.5l5-4.5 3.8 3.2 3-2.6 5.2 4.4", "M14.6 9.2a1.6 1.6 0 1 0 0 .01"],
  status: ["M3 12.5h4l2.5-6.5 4.5 13 2.5-6.5H21"],
  blog: ["M5 6h14", "M5 10.5h14", "M5 15h9", "M5 19.5h6"],
  car: ["M6.5 10.5l1.6-4.2c.3-.8 1-1.3 1.9-1.3h4c.9 0 1.6.5 1.9 1.3l1.6 4.2", box(3.5, 10.5, 17, 6.5, 2), "M6 17v2.5", "M18 17v2.5", "M7 13.8h2", "M15 13.8h2"],
  launcher: [box(2.5, 4.5, 19, 15, 2.5), box(6, 8.5, 3.4, 3.4, 0.9), box(10.3, 8.5, 3.4, 3.4, 0.9), box(14.6, 8.5, 3.4, 3.4, 0.9), "M6.5 15.5h11"],
  home: ["M4 11.2L12 4.5l8 6.7", "M6.5 9.5V19.5h11V9.5"],
};

const github =
  "M12 2a10 10 0 0 0-3.16 19.49c.5.09.69-.22.69-.48v-1.7c-2.78.6-3.37-1.34-3.37-1.34-.46-1.16-1.11-1.47-1.11-1.47-.91-.62.07-.61.07-.61 1 .07 1.53 1.04 1.53 1.04.9 1.52 2.34 1.08 2.91.83.09-.65.35-1.09.63-1.34-2.22-.25-4.55-1.11-4.55-4.94 0-1.09.39-1.98 1.03-2.68-.1-.25-.45-1.27.1-2.65 0 0 .84-.27 2.75 1.02a9.5 9.5 0 0 1 5 0c1.91-1.29 2.75-1.02 2.75-1.02.55 1.38.2 2.4.1 2.65.64.7 1.03 1.59 1.03 2.68 0 3.84-2.34 4.68-4.57 4.93.36.31.68.92.68 1.85v2.74c0 .27.18.58.69.48A10 10 0 0 0 12 2z";

const paths = computed(() => strokes[props.name] ?? []);
</script>

<template>
  <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">
    <path v-if="name === 'github'" :d="github" fill="currentColor" />
    <path v-for="d in paths" v-else :key="d" :d="d" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
  </svg>
</template>
