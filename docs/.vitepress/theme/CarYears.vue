<script setup lang="ts">
import { YEARS } from "./cars";
</script>

<template>
  <table>
    <thead>
      <tr>
        <th>From</th>
        <th>Brands</th>
      </tr>
    </thead>
    <tbody>
      <tr v-for="[year, brands] in YEARS" :key="year">
        <td>{{ year || "Coming soon" }}</td>
        <td>{{ brands.join(", ") }}</td>
      </tr>
    </tbody>
  </table>
</template>
