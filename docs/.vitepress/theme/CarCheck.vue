<script setup lang="ts">
import { computed, ref } from "vue";
import { CARS, NOT_LISTED, check } from "./cars";

const FIRST = 2010;
const LAST = 2027;
const years = Array.from({ length: LAST - FIRST + 1 }, (_, i) => LAST - i);
const brand = ref("Toyota");
const year = ref(2020);
const result = computed(() => check(brand.value, year.value));
</script>

<template>
  <section class="check" aria-label="Check your car for Android Auto">
    <div class="fields">
      <label
        >Brand
        <select v-model="brand">
          <optgroup label="On Google's list">
            <option v-for="[name] in CARS" :key="name" :value="name">{{ name }}</option>
          </optgroup>
          <optgroup label="Not on Google's list">
            <option v-for="name in NOT_LISTED" :key="name" :value="name">{{ name }}</option>
          </optgroup>
        </select>
      </label>
      <label
        >Model year
        <select v-model.number="year">
          <option v-for="y in years" :key="y" :value="y">{{ y === FIRST ? `${y} or older` : y }}</option>
        </select>
      </label>
    </div>
    <div aria-live="polite">
      <template v-if="result.verdict === 'listed'">
        <p class="answer">Probably. Google lists {{ brand }} models from {{ result.from }} on.</p>
        <p>
          Not every model and trim has it. Look for Android Auto in the car's settings or phone menu, or in the spec sheet for your exact year. The same place says whether it works
          without a cable.
        </p>
      </template>
      <template v-else-if="result.verdict === 'before'">
        <p class="answer">Probably not. Google's list for {{ brand }} starts in {{ result.from }}.</p>
        <p>Ask the dealer whether a software update adds it. If not, a stereo with Android Auto can replace the factory one.</p>
      </template>
      <template v-else-if="result.verdict === 'soon'">
        <p class="answer">Google's list says “Coming soon” for {{ brand }}.</p>
        <p>Google gives no years for it. Check the spec sheet for your model or ask the dealer.</p>
      </template>
      <template v-else>
        <p class="answer">{{ brand }} is not on Google's list.</p>
        <p>That alone does not mean the car lacks it. Check the maker's spec sheet for your model and country.</p>
      </template>
    </div>
  </section>
</template>

<style scoped>
.check {
  margin: 28px 0;
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 18px;
  background: var(--panel);
}
.fields {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}
label {
  min-width: 0;
  font-weight: 500;
}
select {
  display: block;
  width: 100%;
  min-height: 46px;
  margin-top: 7px;
  padding: 0 12px;
  border: 1px solid var(--outline);
  border-radius: 12px;
  background: #0c0f19;
  color: var(--ink);
  font: inherit;
  font-weight: 400;
}
select:focus-visible {
  outline: 2px solid var(--cyan);
  outline-offset: 2px;
}
.doc .check p {
  margin: 8px 0 0;
}
.doc .check .answer {
  margin-top: 20px;
  color: var(--ink);
  font-size: 1.15rem;
  font-weight: 500;
}
</style>
