/**
 * Google's Android Auto vehicle list, read on 30 December 2026:
 * https://www.android.com/auto/compatibility/vehicles/
 * The number is the first model year Google gives for the brand, 0 stands for "Coming soon".
 */
export const CARS: [brand: string, from: number][] = [
  ["Abarth", 2017],
  ["Acura", 2017],
  ["Alfa Romeo", 2017],
  ["Aston Martin", 2018],
  ["Audi", 2016],
  ["Bentley", 2021],
  ["BMW", 2019],
  ["Borgward", 2018],
  ["Buick", 2016],
  ["BYD", 2022],
  ["Cadillac", 2016],
  ["Chevrolet", 2016],
  ["Chrysler", 2017],
  ["Citroën", 2017],
  ["Dacia", 0],
  ["Dodge", 2017],
  ["DS", 2017],
  ["Ferrari", 2019],
  ["Fiat", 2017],
  ["Ford", 2017],
  ["Genesis", 2016],
  ["GMC", 2016],
  ["HAVAL", 2022],
  ["Holden", 2016],
  ["Honda", 2016],
  ["Hyundai", 2015],
  ["INFINITI", 2020],
  ["Iveco", 2019],
  ["Jaguar", 2019],
  ["Jeep", 2017],
  ["Karma", 2018],
  ["Kia", 2014],
  ["Koenigsegg", 0],
  ["Lada", 0],
  ["Lamborghini", 2016],
  ["Land Rover", 2019],
  ["Lexus", 2020],
  ["Lifan", 0],
  ["Lincoln", 2017],
  ["Luxgen", 2024],
  ["Mahindra", 2015],
  ["Maruti Suzuki", 2014],
  ["Maserati", 2017],
  ["Mazda", 2018],
  ["Mercedes-Benz", 2017],
  ["MG", 2017],
  ["Mitsubishi", 2016],
  ["Nissan", 2018],
  ["Opel", 2016],
  ["ORA", 2023],
  ["Peugeot", 2017],
  ["POER", 2023],
  ["Porsche", 2022],
  ["Ram", 2018],
  ["Renault", 2017],
  ["Renault Samsung Motors", 2017],
  ["Seat", 2016],
  ["Skoda", 2016],
  ["Smart", 2017],
  ["SsangYong", 2017],
  ["Subaru", 2017],
  ["Suzuki", 2016],
  ["TANK", 2022],
  ["Tata Motors", 2017],
  ["Toyota", 2018],
  ["Vauxhall", 2016],
  ["Vinfast", 2022],
  ["Volkswagen", 2016],
  ["Volvo", 2017],
  ["Wey", 2022],
];

/** Brands people look for that were not on the list that day. */
export const NOT_LISTED = ["Chery", "Cupra", "Jaecoo", "MINI", "Omoda", "Polestar", "Rivian", "Tesla", "Togg"];

export const YEARS: [year: number, brands: string[]][] = [...new Set(CARS.map(([, from]) => from))]
  .sort((a, b) => (a || 9999) - (b || 9999))
  .map((year) => [year, CARS.filter(([, from]) => from === year).map(([brand]) => brand)]);

export type Verdict = "listed" | "before" | "soon" | "missing";

export function check(brand: string, year: number): { verdict: Verdict; from: number } {
  const from = CARS.find(([name]) => name === brand)?.[1];
  if (from === undefined) return { verdict: "missing", from: 0 };
  if (!from) return { verdict: "soon", from };
  return { verdict: year >= from ? "listed" : "before", from };
}
