export interface Adapter {
  name: string;
  url: string;
  /** What the car needs on its USB port. Empty: the maker only names cars that have both. */
  car: ("aa" | "carplay")[];
  /** Phones that are wireless afterwards. */
  phone: ("android" | "iphone")[];
  note: string;
}

/** From the makers' product pages, read on 31 December 2026. */
export const ADAPTERS: Adapter[] = [
  {
    name: "Motorola MA1",
    url: "https://www.motorola.com/us/en/p/motoaccessories/accessories/auto-accessories/ma1",
    car: ["aa"],
    phone: ["android"],
    note: "for cars with wired Android Auto. Motorola says it does not work with Mitsubishi.",
  },
  {
    name: "AAWireless TWO",
    url: "https://www.aawireless.io/en/products/aawireless-two",
    car: ["aa"],
    phone: ["android"],
    note: "for cars with wired Android Auto. Several phones, with a button to switch.",
  },
  {
    name: "CarlinKit A2A",
    url: "https://www.carlinkit.com/a2a",
    car: ["aa"],
    phone: ["android"],
    note: "for cars with wired Android Auto. The wired connection keeps working too.",
  },
  {
    name: "AAWireless TWO+",
    url: "https://www.aawireless.io/en/products/aawireless-two-plus",
    car: [],
    phone: ["android", "iphone"],
    note: "for cars with wired Android Auto and CarPlay.",
  },
  {
    name: "CarlinKit 5.0 (2air)",
    url: "https://www.carlinkit.com/2air",
    car: ["carplay"],
    phone: ["android", "iphone"],
    note: "turns wired CarPlay into wireless CarPlay and Android Auto.",
  },
  {
    name: "CarlinKit CP2A-M",
    url: "https://www.carlinkit.com/cp2a-m",
    car: ["carplay"],
    phone: ["android", "iphone"],
    note: "needs wired CarPlay in the car and gives both systems without a cable.",
  },
];
