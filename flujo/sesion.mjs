// Inicia sesión con el usuario de prueba y guarda la sesión, para que el agente nunca vea la clave.
import { chromium } from 'playwright';

const { DEV_URL, SGO_DEV_EMAIL, SGO_DEV_PASSWORD, SESION } = process.env;
const navegador = await chromium.launch();
const pagina = await navegador.newPage();
await pagina.goto(`${DEV_URL}/login`, { waitUntil: 'networkidle' });
await pagina.fill('input[formcontrolname="email"]', SGO_DEV_EMAIL);
await pagina.fill('input[formcontrolname="password"]', SGO_DEV_PASSWORD);
await pagina.click('button[type="submit"]');
await pagina.waitForURL(u => !u.pathname.includes('/login'), { timeout: 60000 });
await pagina.context().storageState({ path: SESION });
await navegador.close();
