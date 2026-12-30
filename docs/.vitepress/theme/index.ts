import type { Theme } from "vitepress";
import "@fontsource/roboto/400.css";
import "@fontsource/roboto/500.css";
import "./style.css";
import Layout from "./Layout.vue";
import SymptomFinder from "./SymptomFinder.vue";

export default {
  Layout,
  enhanceApp({ app }) {
    app.component("SymptomFinder", SymptomFinder);
  },
} satisfies Theme;
