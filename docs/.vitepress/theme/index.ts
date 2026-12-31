import type { Theme } from "vitepress";
import "@fontsource/roboto/400.css";
import "@fontsource/roboto/500.css";
import "./style.css";
import Layout from "./Layout.vue";
import AdapterFinder from "./AdapterFinder.vue";
import CarCheck from "./CarCheck.vue";
import CarPlayFinder from "./CarPlayFinder.vue";
import CarYears from "./CarYears.vue";
import LauncherFinder from "./LauncherFinder.vue";
import SymptomFinder from "./SymptomFinder.vue";

export default {
  Layout,
  enhanceApp({ app }) {
    app.component("AdapterFinder", AdapterFinder);
    app.component("CarCheck", CarCheck);
    app.component("CarPlayFinder", CarPlayFinder);
    app.component("CarYears", CarYears);
    app.component("LauncherFinder", LauncherFinder);
    app.component("SymptomFinder", SymptomFinder);
  },
} satisfies Theme;
