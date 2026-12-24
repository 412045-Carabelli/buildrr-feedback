import * as THREE from 'three';
import { RoundedBoxGeometry } from 'three/examples/jsm/geometries/RoundedBoxGeometry.js';

export const COLOR = {
  violeta: 0x8a4fd0,
  violetaClaro: 0xa982e6,
  violetaOscuro: 0x5b3391,
  lima: 0xc6e53f,
  pared: 0xd9b7a8,
  piso: 0xd7ae9d,
  mueble: 0xe7cfd2,
  muebleSombra: 0xb99aa8,
  robot: 0xf6f0ea,
  hoja: 0x86b83a
};

const materiales = new Map<string, THREE.MeshStandardMaterial>();

export function mat(color: number, rugosidad = 0.65): THREE.MeshStandardMaterial {
  const clave = `${color}-${rugosidad}`;
  let m = materiales.get(clave);
  if (!m) {
    m = new THREE.MeshStandardMaterial({ color, roughness: rugosidad });
    materiales.set(clave, m);
  }
  return m;
}

function solido(geo: THREE.BufferGeometry, m: THREE.Material): THREE.Mesh {
  const malla = new THREE.Mesh(geo, m);
  malla.castShadow = true;
  malla.receiveShadow = true;
  return malla;
}

export function caja(ancho: number, alto: number, fondo: number, m: THREE.Material, radio = 0.04): THREE.Mesh {
  const r = Math.min(radio, ancho / 2.01, alto / 2.01, fondo / 2.01);
  return solido(new RoundedBoxGeometry(ancho, alto, fondo, 3, r), m);
}

export function cilindro(arriba: number, abajo: number, alto: number, m: THREE.Material, lados = 24): THREE.Mesh {
  return solido(new THREE.CylinderGeometry(arriba, abajo, alto, lados), m);
}

export function bola(radio: number, m: THREE.Material): THREE.Mesh {
  return solido(new THREE.SphereGeometry(radio, 24, 18), m);
}

/** Pone una pieza en su lugar y la devuelve, para encadenar. */
export function en<T extends THREE.Object3D>(objeto: T, x: number, y: number, z: number, giroY = 0): T {
  objeto.position.set(x, y, z);
  objeto.rotation.y = giroY;
  return objeto;
}

/** Un dibujo 2D sobre un plano: pantallas, cuadros y el paisaje de la ventana. */
export function lienzo(ancho: number, alto: number, dibujar: (c: CanvasRenderingContext2D, w: number, h: number) => void): THREE.Mesh {
  const canvas = document.createElement('canvas');
  canvas.width = 512;
  canvas.height = Math.round((512 * alto) / ancho);
  dibujar(canvas.getContext('2d')!, canvas.width, canvas.height);
  const textura = new THREE.CanvasTexture(canvas);
  textura.colorSpace = THREE.SRGBColorSpace;
  return new THREE.Mesh(new THREE.PlaneGeometry(ancho, alto), new THREE.MeshBasicMaterial({ map: textura, toneMapped: false }));
}
