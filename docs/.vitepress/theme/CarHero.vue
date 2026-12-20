<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from "vue";
import type { CarView } from "./car/scene";

/** Matches PAINTS in car/scene.ts; kept here so the buttons render before three.js loads. */
const paints = [
  { label: "White", css: "#dfe3e7" },
  { label: "Graphite", css: "#2c3238" },
  { label: "Red", css: "#7d1218" },
];

const stage = ref<HTMLElement>();
const ready = ref(false);
const unsupported = ref(false);
const paint = ref(0);
let view: CarView | undefined;

onMounted(async () => {
  try {
    const { mountCar } = await import("./car/scene");
    if (!stage.value) return;
    view = mountCar(stage.value);
    requestAnimationFrame(() => (ready.value = true));
  } catch {
    unsupported.value = true;
  }
});

onBeforeUnmount(() => view?.dispose());

function choose(i: number) {
  paint.value = i;
  view?.setPaint(i);
}
</script>

<template>
  <figure class="viewport" :class="{ ready }">
    <div ref="stage" class="stage" role="img" aria-label="Three-dimensional drawing of an Omoda 5 (2023) with its length, wheelbase, width and height in millimetres">
      <p v-if="unsupported" class="unsupported">This drawing needs WebGL, which this browser has turned off.</p>
    </div>
    <figcaption>
      <span>Omoda 5 (2023) drawn in code from Chery's published dimensions, in millimetres. Not a photo or a scan. Drag to turn it.</span>
      <span class="paints" role="group" aria-label="Paint">
        <button v-for="(p, i) in paints" :key="p.label" type="button" :aria-pressed="paint === i" @click="choose(i)">
          <span class="chip" :style="{ background: p.css }" aria-hidden="true"></span>{{ p.label }}
        </button>
      </span>
    </figcaption>
  </figure>
</template>
