export const repoUrl = "https://github.com/halitsever/omodroid";

/** Works once a release carries the zip that apps/package.sh writes. */
export const downloadUrl = `${repoUrl}/releases/latest/download/omodroid-apps.zip`;

export const blogLink = "/blog/";

/** Pages that also exist in Turkish under tr/. */
export const translated = ["install", "omoda-5-launcher"];

/** The site's pages as launcher tiles, in the order the home screen and the page footers show them. */
export const pages = [
  { link: "/install", label: "Install guide", labelTr: "Kurulum rehberi", glyph: "guide", tone: "blue" },
  { link: "/status", label: "Project status", labelTr: "Proje durumu", glyph: "status", tone: "purple" },
  { link: "/omoda-5-launcher", label: "Omoda 5 screen", labelTr: "Omoda 5 ekranı", glyph: "car", tone: "green" },
  { link: "/android-car-launcher", label: "Car launchers", labelTr: "Araç launcher'ları", glyph: "launcher", tone: "steel" },
  { link: blogLink, label: "Blog", labelTr: "Blog", glyph: "blog", tone: "red" },
];
