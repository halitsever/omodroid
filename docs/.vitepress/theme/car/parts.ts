import {
  BoxGeometry,
  BufferGeometry,
  CatmullRomCurve3,
  CircleGeometry,
  CylinderGeometry,
  ExtrudeGeometry,
  Float32BufferAttribute,
  Group,
  LatheGeometry,
  LineSegments,
  type Material,
  Mesh,
  Path,
  Shape,
  SphereGeometry,
  TorusGeometry,
  TubeGeometry,
  Vector2,
  Vector3,
} from "three";
import { ARCH_R, type Body, FRONT_AXLE, HALF_RING, HALF_W, REAR_AXLE, RING, SEGMENT_SAMPLES, TRACK, WHEEL_R, bottomY, halfWidth, pillarX, sideZ } from "./body";

export interface Materials {
  paint: Material;
  glass: Material;
  black: Material;
  plastic: Material;
  chrome: Material;
  tire: Material;
  rim: Material;
  rimDark: Material;
  brake: Material;
  mirror: Material;
  liner: Material;
}

/** A band that hugs the body side: each column is a list of [x, y, offset from the surface]. Built for both sides. */
function band(columns: [number, number, number][][], material: Material) {
  const rows = columns[0].length;
  const group = new Group();
  for (const side of [1, -1]) {
    const positions: number[] = [];
    for (const column of columns) for (const [x, y, offset] of column) positions.push(x, y, side * (sideZ(x, y) + offset));
    const index: number[] = [];
    for (let c = 0; c < columns.length - 1; c++) {
      for (let r = 0; r < rows - 1; r++) {
        const a = c * rows + r;
        const b = a + rows;
        if (side === 1) index.push(a, a + 1, b, b, a + 1, b + 1);
        else index.push(a, b, a + 1, b, b + 1, a + 1);
      }
    }
    const geometry = new BufferGeometry();
    geometry.setAttribute("position", new Float32BufferAttribute(positions, 3));
    geometry.setIndex(index);
    geometry.computeVertexNormals();
    group.add(new Mesh(geometry, material));
  }
  return group;
}

/** Black flares around the arches, which also hide the cut edge of the shell. */
function archFlares(m: Materials) {
  const group = new Group();
  for (const axle of [FRONT_AXLE, REAR_AXLE]) {
    const columns: [number, number, number][][] = [];
    const start = Math.asin((bottomY(axle) - WHEEL_R) / ARCH_R);
    for (let i = 0; i <= 56; i++) {
      const a = start + ((Math.PI - 2 * start) * i) / 56;
      const at = (r: number, offset: number): [number, number, number] => [axle + r * Math.cos(a), WHEEL_R + r * Math.sin(a), offset];
      columns.push([at(ARCH_R + 0.01, -0.1), at(ARCH_R, 0.004), at(ARCH_R + 0.012, 0.016), at(ARCH_R + 0.045, 0.014), at(ARCH_R + 0.075, 0.001)]);
    }
    group.add(band(columns, m.plastic));
  }
  return group;
}

/** The black sill between the arches. */
function sills(m: Materials) {
  const columns: [number, number, number][][] = [];
  const from = REAR_AXLE + ARCH_R - 0.02;
  const to = FRONT_AXLE - ARCH_R + 0.02;
  for (let i = 0; i <= 40; i++) {
    const x = from + ((to - from) * i) / 40;
    const yb = bottomY(x);
    columns.push([
      [x, yb + 0.004, -0.04],
      [x, yb + 0.02, 0.006],
      [x, yb + 0.14, 0.008],
      [x, yb + 0.175, 0.001],
    ]);
  }
  return band(columns, m.plastic);
}

/** Dark housings behind the arches, so the inside of the shell never shows. */
function housings(m: Materials) {
  const group = new Group();
  for (const axle of [FRONT_AXLE, REAR_AXLE]) {
    for (const side of [1, -1]) {
      const tube = new Mesh(new CylinderGeometry(ARCH_R + 0.01, ARCH_R + 0.01, 0.42, 40, 1, true), m.liner);
      tube.rotation.x = Math.PI / 2;
      tube.position.set(axle, WHEEL_R, side * (HALF_W - 0.21));
      const back = new Mesh(new CircleGeometry(ARCH_R + 0.01, 40), m.liner);
      back.position.set(axle, WHEEL_R, side * (HALF_W - 0.42));
      group.add(tube, back);
    }
  }
  return group;
}

/** An 18 inch twin five-spoke wheel on a 215/55 tyre, facing +z. */
function wheel(m: Materials) {
  const group = new Group();
  const profile = [
    [0.232, -0.1],
    [0.27, -0.112],
    [0.318, -0.113],
    [0.338, -0.105],
    [0.347, -0.085],
    [0.349, 0],
    [0.347, 0.085],
    [0.338, 0.105],
    [0.318, 0.113],
    [0.27, 0.112],
    [0.232, 0.1],
  ].map(([r, y]) => new Vector2(r, y));
  const tire = new LatheGeometry(profile, 72);
  tire.rotateX(Math.PI / 2);
  group.add(new Mesh(tire, m.tire));

  const face = new Shape().absarc(0, 0, 0.226, 0, Math.PI * 2, false);
  const window = (centre: number, inner: number, outer: number, width: number) => {
    const path = new Path();
    path.absarc(0, 0, outer, centre - width / 2, centre + width / 2, false);
    path.absarc(0, 0, inner, centre + width * 0.32, centre - width * 0.32, true);
    return path;
  };
  for (let p = 0; p < 5; p++) {
    const base = (p / 5) * Math.PI * 2;
    face.holes.push(window(base + Math.PI / 5, 0.09, 0.205, 0.42), window(base, 0.13, 0.2, 0.1));
  }
  const rim = new ExtrudeGeometry(face, { depth: 0.026, bevelEnabled: true, bevelThickness: 0.008, bevelSize: 0.005, bevelSegments: 3, curveSegments: 64 });
  rim.translate(0, 0, 0.056);
  group.add(new Mesh(rim, m.rim));

  const barrel = new CylinderGeometry(0.226, 0.226, 0.2, 64, 1, true);
  barrel.rotateX(Math.PI / 2);
  group.add(new Mesh(barrel, m.rimDark));
  const lip = new Mesh(new TorusGeometry(0.226, 0.007, 8, 72), m.rim);
  lip.position.z = 0.092;
  group.add(lip);
  const hub = new CylinderGeometry(0.062, 0.072, 0.03, 40);
  hub.rotateX(Math.PI / 2);
  hub.translate(0, 0, 0.088);
  group.add(new Mesh(hub, m.rimDark));

  const disc = new CylinderGeometry(0.17, 0.17, 0.026, 48);
  disc.rotateX(Math.PI / 2);
  group.add(new Mesh(disc, m.brake));
  const caliper = new Mesh(new BoxGeometry(0.1, 0.13, 0.07), m.rimDark);
  caliper.position.set(-0.12, 0.09, 0.015);
  caliper.rotation.z = 0.6;
  group.add(caliper);
  return group;
}

function mirrors(m: Materials) {
  const group = new Group();
  for (const side of [1, -1]) {
    const shell = new SphereGeometry(1, 32, 20, Math.PI / 2, Math.PI);
    shell.scale(0.12, 0.072, 0.115);
    const housing = new Mesh(shell, m.black);
    housing.position.set(0.8, 1.1, side * 1.0);
    const glass = new Mesh(new CircleGeometry(1, 32), m.mirror);
    glass.scale.set(0.108, 0.064, 1);
    glass.rotation.y = -Math.PI / 2;
    glass.position.set(0.799, 1.1, side * 1.0);
    const arm = new Mesh(new BoxGeometry(0.07, 0.035, 0.12), m.black);
    arm.position.set(0.84, 1.065, side * 0.91);
    group.add(housing, glass, arm);
  }
  return group;
}

/** Bright trim along the window line and the top of the side glass, both sides. */
function windowTrim(body: Body, m: Materials) {
  const group = new Group();
  const along = (k: number, keep: (x: number, y: number) => boolean) => {
    for (const side of [1, -1]) {
      const index = side === 1 ? k : RING - 1 - k;
      const points: Vector3[] = [];
      body.rings.forEach((ring, s) => {
        if (s % 3) return;
        const x = ring[index * 3];
        const y = ring[index * 3 + 1];
        if (keep(x, y)) points.push(new Vector3(x, y, ring[index * 3 + 2] + side * 0.004));
      });
      if (points.length > 3) group.add(new Mesh(new TubeGeometry(new CatmullRomCurve3(points), points.length * 2, 0.006, 6), m.chrome));
    }
  };
  along(6 * SEGMENT_SAMPLES, (x, y) => x < pillarX(y) - 0.02 && x > -1.8);
  along(7 * SEGMENT_SAMPLES, (x, y) => x < pillarX(y) - 0.075 && x > -1.8);
  return group;
}

export function buildParts(body: Body, m: Materials) {
  const group = new Group();
  group.add(archFlares(m), sills(m), housings(m), mirrors(m), windowTrim(body, m));
  for (const axle of [FRONT_AXLE, REAR_AXLE]) {
    for (const side of [1, -1]) {
      const w = wheel(m);
      w.position.set(axle, WHEEL_R, (side * TRACK) / 2);
      w.scale.z = side;
      group.add(w);
    }
  }
  return group;
}

/** The line drawing the car starts as: every tenth section and the long lines through the control points. */
export function lineDrawing(body: Body, material: Material) {
  const positions: number[] = [];
  const push = (r: Float32Array, i: number) => positions.push(r[i * 3], r[i * 3 + 1], r[i * 3 + 2]);
  body.rings.forEach((ring, s) => {
    if (s % 10 && s !== body.rings.length - 1) return;
    for (let k = 0; k < RING - 1; k++) {
      push(ring, k);
      push(ring, k + 1);
    }
  });
  const longs = [1, 3, 4, 5, 6, 7, 8].map((c) => c * SEGMENT_SAMPLES).concat([HALF_RING - 1]);
  for (const k of longs) {
    for (const index of new Set([k, RING - 1 - k])) {
      for (let s = 0; s < body.rings.length - 1; s++) {
        push(body.rings[s], index);
        push(body.rings[s + 1], index);
      }
    }
  }
  for (const axle of [FRONT_AXLE, REAR_AXLE]) {
    for (const side of [1, -1]) {
      for (const r of [WHEEL_R, 0.226]) {
        for (let i = 0; i < 48; i++) {
          const a0 = (i / 48) * Math.PI * 2;
          const a1 = ((i + 1) / 48) * Math.PI * 2;
          const z = (side * TRACK) / 2 + side * 0.1;
          positions.push(axle + r * Math.cos(a0), WHEEL_R + r * Math.sin(a0), z, axle + r * Math.cos(a1), WHEEL_R + r * Math.sin(a1), z);
        }
      }
    }
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute("position", new Float32BufferAttribute(positions, 3));
  return new LineSegments(geometry, material);
}

export { halfWidth };
