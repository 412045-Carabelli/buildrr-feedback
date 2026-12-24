import * as THREE from 'three';
import { bola, caja, cilindro, en, lienzo, mat, COLOR } from './piezas';

const VIOLETA = '#9a63dd';
const LILA = '#b793ee';
const LIMA = '#cbe84a';

function paisaje(c: CanvasRenderingContext2D, w: number, h: number): void {
  c.fillStyle = VIOLETA;
  c.fillRect(0, 0, w, h);
  c.fillStyle = LIMA;
  c.beginPath();
  c.arc(w * 0.76, h * 0.3, h * 0.13, 0, Math.PI * 2);
  c.fill();
  const loma = (color: string, y: number, fase: number) => {
    c.fillStyle = color;
    c.beginPath();
    c.moveTo(0, h);
    for (let x = 0; x <= w; x += 8) c.lineTo(x, h * y + Math.sin(x / 70 + fase) * h * 0.12);
    c.lineTo(w, h);
    c.fill();
  };
  loma(LIMA, 0.62, 0);
  loma(LILA, 0.78, 1.8);
}

function cohete(c: CanvasRenderingContext2D, w: number, h: number): void {
  c.fillStyle = VIOLETA;
  c.fillRect(0, 0, w, h);
  c.fillStyle = LILA;
  for (const [x, y, r] of [[0.1, 1, 0.3], [0.32, 0.95, 0.22], [0.55, 1.05, 0.3], [0.8, 0.98, 0.25]]) {
    c.beginPath();
    c.arc(w * x, h * y, h * r, 0, Math.PI * 2);
    c.fill();
  }
  c.save();
  c.translate(w * 0.62, h * 0.42);
  c.rotate(Math.PI / 4);
  c.fillStyle = 'rgba(255,255,255,.45)';
  c.beginPath();
  c.moveTo(-18, 70);
  c.lineTo(18, 70);
  c.lineTo(48, 190);
  c.lineTo(-48, 190);
  c.fill();
  c.fillStyle = '#f4eefb';
  c.beginPath();
  c.ellipse(0, 0, 34, 84, 0, 0, Math.PI * 2);
  c.fill();
  c.fillStyle = LIMA;
  c.beginPath();
  c.moveTo(-28, 30);
  c.lineTo(-62, 86);
  c.lineTo(-20, 66);
  c.moveTo(28, 30);
  c.lineTo(62, 86);
  c.lineTo(20, 66);
  c.fill();
  c.beginPath();
  c.arc(0, -18, 15, 0, Math.PI * 2);
  c.fill();
  c.restore();
}

function editor(c: CanvasRenderingContext2D, w: number, h: number): void {
  c.fillStyle = '#2b2145';
  c.fillRect(0, 0, w, h);
  const anchos = [120, 220, 160, 90, 250, 190, 140, 210];
  anchos.forEach((a, i) => {
    c.fillStyle = i % 3 === 0 ? LIMA : LILA;
    c.fillRect(24 + (i % 3) * 26, 22 + i * (h - 40) / anchos.length, a, 13);
  });
}

function ventana(c: CanvasRenderingContext2D, w: number, h: number): void {
  const cielo = c.createLinearGradient(0, 0, 0, h);
  cielo.addColorStop(0, '#f7a878');
  cielo.addColorStop(1, '#ffd9b0');
  c.fillStyle = cielo;
  c.fillRect(0, 0, w, h);
  const edificios = [[0.04, 0.45], [0.15, 0.62], [0.27, 0.38], [0.4, 0.55], [0.55, 0.3], [0.68, 0.66], [0.8, 0.44], [0.9, 0.56]];
  edificios.forEach(([x, alto], i) => {
    c.fillStyle = i % 2 ? '#c98a93' : '#b9809a';
    c.fillRect(w * x, h * (1 - alto), w * 0.09, h * alto);
  });
}

/** Tablero con patas macizas, como los escritorios de la imagen. */
export function escritorio(ancho: number, fondo: number): THREE.Group {
  const g = new THREE.Group();
  g.add(en(caja(ancho, 0.1, fondo, mat(COLOR.mueble), 0.04), 0, 0.78, 0));
  for (const x of [-1, 1]) {
    g.add(en(caja(0.34, 0.73, fondo - 0.16, mat(COLOR.muebleSombra), 0.05), x * (ancho / 2 - 0.24), 0.365, 0));
  }
  return g;
}

export function silla(color: number): THREE.Group {
  const g = new THREE.Group();
  const m = mat(color, 0.9);
  g.add(
    en(caja(0.56, 0.12, 0.52, m, 0.06), 0, 0.4, 0),
    en(caja(0.54, 0.62, 0.13, m, 0.07), 0, 0.78, -0.3),
    en(cilindro(0.04, 0.04, 0.3, mat(0x3a3150)), 0, 0.2, 0),
    en(cilindro(0.3, 0.32, 0.05, mat(0x3a3150)), 0, 0.05, 0)
  );
  return g;
}

export function monitor(ancho: number, alto: number, dibujo = editor): THREE.Group {
  const g = new THREE.Group();
  g.add(
    en(caja(ancho + 0.08, alto + 0.08, 0.07, mat(0x3b3358, 0.4), 0.04), 0, alto / 2 + 0.22, 0),
    en(lienzo(ancho, alto, dibujo), 0, alto / 2 + 0.22, 0.037),
    en(cilindro(0.03, 0.03, 0.22, mat(0x3b3358)), 0, 0.11, -0.02),
    en(caja(0.3, 0.03, 0.18, mat(0x3b3358)), 0, 0.015, 0)
  );
  return g;
}

export function planta(alto = 1): THREE.Group {
  const g = new THREE.Group();
  g.add(en(caja(0.72, 0.7, 0.72, mat(COLOR.mueble), 0.08), 0, 0.35, 0));
  const hojas = [mat(COLOR.hoja, 0.6), mat(0xa6cc45, 0.6)];
  for (let i = 0; i < 13; i++) {
    const angulo = i * 2.4;
    const altura = 0.7 + alto * (0.3 + (i / 13) * 1.1);
    const lejos = 0.42 - (i / 13) * 0.24;
    const hoja = en(bola(0.42, hojas[i % 2]), Math.cos(angulo) * lejos, altura, Math.sin(angulo) * lejos);
    hoja.scale.set(0.5, 0.14, 1.05);
    hoja.rotation.order = 'YXZ';
    hoja.rotation.set(-0.55 - (i / 13) * 0.5, -angulo + Math.PI / 2, 0);
    const tallo = cilindro(0.02, 0.03, altura - 0.6, hojas[0]);
    tallo.position.set(hoja.position.x / 3, (altura + 0.6) / 2, hoja.position.z / 3);
    g.add(tallo, hoja);
  }
  return g;
}

export function lampara(): THREE.Group {
  const g = new THREE.Group();
  const pantalla = new THREE.Mesh(new THREE.SphereGeometry(0.46, 28, 14, 0, Math.PI * 2, 0, Math.PI / 2), mat(COLOR.lima, 0.4));
  pantalla.scale.y = 0.75;
  const luz = en(new THREE.Mesh(new THREE.CircleGeometry(0.4, 24), new THREE.MeshBasicMaterial({ color: 0xfff3c4 })), 0, 0.01, 0);
  luz.rotation.x = Math.PI / 2;
  g.add(pantalla, luz, en(cilindro(0.012, 0.012, 2, mat(0x3a3150)), 0, 1.3, 0));
  return g;
}

/** En L: el largo va contra la izquierda y el corto al fondo. Aparte, un diván adelante y un puf. */
export function sillon(): THREE.Group {
  const g = new THREE.Group();
  const lima = mat(COLOR.lima, 1);
  const violeta = mat(COLOR.violeta, 1);
  const alfombra = cilindro(1, 1, 0.03, mat(COLOR.violetaClaro, 1), 48);
  alfombra.scale.set(2.7, 1, 2.9);
  g.add(en(alfombra, 0.25, 0.015, 0.2));
  g.add(
    en(caja(1.05, 0.42, 4.5, lima, 0.2), -1.0, 0.23, 0.1),
    en(caja(0.42, 0.7, 4.5, violeta, 0.2), -1.6, 0.66, 0.1),
    en(caja(2.4, 0.42, 1.05, lima, 0.2), 0.45, 0.23, -2.15),
    en(caja(2.4, 0.7, 0.4, violeta, 0.2), 0.3, 0.66, -2.72),
    en(caja(2.3, 0.42, 1.0, lima, 0.3), 0.85, 0.23, 2.45),
    en(caja(0.4, 0.62, 1.0, violeta, 0.2), -0.35, 0.45, 2.45),
    en(cilindro(0.42, 0.46, 0.4, violeta, 32), 1.85, 0.2, 0.9),
    en(cilindro(0.55, 0.55, 0.42, mat(COLOR.mueble), 36), 0.45, 0.21, 0.1),
    en(bola(0.24, mat(COLOR.violeta, 0.25)), 0.45, 0.66, 0.1)
  );
  return g;
}

export function sala(): THREE.Group {
  const g = new THREE.Group();
  const piso = en(caja(30, 0.3, 24, mat(COLOR.piso, 0.8)), 0, -0.15, 4);
  g.add(piso);
  for (let x = -12.8; x <= 14.4; x += 1.6) g.add(en(caja(0.02, 0.005, 24, mat(0xc2998c)), x, 0.003, 4));
  for (let z = -5; z <= 11.6; z += 1.6) g.add(en(caja(30, 0.005, 0.02, mat(0xc2998c)), 0, 0.003, z));

  g.add(en(caja(30, 9, 0.3, mat(COLOR.pared)), 3, 4.5, -6.1));
  g.add(en(caja(0.3, 9, 24, mat(COLOR.pared)), -8.6, 4.5, 4));

  // Nicho violeta con arco y la pantalla grande.
  const violeta = mat(COLOR.violeta, 0.8);
  g.add(en(caja(4.8, 3.1, 0.2, violeta), -5.7, 1.55, -5.9));
  const arco = cilindro(2.4, 2.4, 0.2, violeta, 48);
  arco.rotation.x = Math.PI / 2;
  arco.scale.z = 0.62;
  arco.position.set(-5.7, 3.1, -5.9);
  g.add(arco);
  g.add(en(caja(3.7, 2.15, 0.14, mat(0x2a2340, 0.3)), -5.6, 2.55, -5.72));
  g.add(en(lienzo(3.5, 1.95, paisaje), -5.6, 2.55, -5.64));
  g.add(en(caja(4.8, 0.85, 0.7, mat(COLOR.violetaOscuro)), -5.7, 0.425, -5.55));
  g.add(en(cilindro(0.34, 0.36, 0.1, mat(COLOR.mueble)), -7.3, 0.9, -5.4));
  g.add(en(bola(0.2, new THREE.MeshStandardMaterial({ color: 0xc9a6ff, emissive: 0x7a4fc0 })), -7.3, 1.18, -5.4));
  g.add(en(bola(0.34, new THREE.MeshStandardMaterial({ color: 0xffffff, transparent: true, opacity: 0.22 })), -7.3, 1.2, -5.4));

  // Dos cuadros.
  const cuadro = (x: number, invertido: boolean) =>
    en(
      lienzo(1.5, 1.7, (c, w, h) => {
        c.fillStyle = invertido ? VIOLETA : LIMA;
        c.fillRect(0, 0, w, h);
        c.fillStyle = invertido ? LIMA : VIOLETA;
        c.beginPath();
        c.moveTo(0, h * 0.75);
        c.bezierCurveTo(w * 0.3, h * 0.2, w * 0.7, h * 0.9, w, h * 0.35);
        c.lineTo(w, 0);
        c.lineTo(0, 0);
        c.fill();
      }),
      x, 2.7, -5.92
    );
  g.add(cuadro(-2.3, false), cuadro(-0.6, true));

  // Ventanal al atardecer con marcos.
  g.add(en(lienzo(6.6, 4.2, ventana), 4.9, 2.9, -5.93));
  const marco = mat(0x4a3550, 0.5);
  for (let i = 0; i <= 5; i++) g.add(en(caja(0.09, 4.3, 0.1, marco), 1.6 + i * 1.32, 2.9, -5.88));
  for (let i = 0; i <= 3; i++) g.add(en(caja(6.7, 0.09, 0.1, marco), 4.9, 0.8 + i * 1.4, -5.88));

  // Franjas de sol que entran por el ventanal.
  const sol = new THREE.MeshBasicMaterial({ color: 0xffd08a, transparent: true, opacity: 0.16, depthWrite: false });
  for (let i = 0; i < 5; i++) {
    const franja = new THREE.Mesh(new THREE.PlaneGeometry(0.75, 7.5), sol);
    franja.rotation.set(-Math.PI / 2, 0, -0.75);
    g.add(en(franja, 0.2 + i * 1.35, 0.012, -2.2 + i * 0.12, 0));
    franja.rotation.set(-Math.PI / 2, 0, -0.75);
  }

  // Escalones a la derecha.
  for (let i = 0; i < 3; i++) {
    g.add(en(caja(2.4 - i * 0.6, 0.22, 2.6, mat(COLOR.mueble), 0.04), 7.3 + i * 0.3, 0.11 + i * 0.22, 3.6));
  }
  return g;
}

export { cohete, editor };
