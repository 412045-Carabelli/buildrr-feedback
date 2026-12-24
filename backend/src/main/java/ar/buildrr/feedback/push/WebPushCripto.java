package ar.buildrr.feedback.push;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

/** Lo mínimo de Web Push con el JDK: cifrado del mensaje (RFC 8291) y firma VAPID (RFC 8292). */
final class WebPushCripto {

  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

  private WebPushCripto() {
  }

  static String codificar(byte[] datos) {
    return B64.encodeToString(datos);
  }

  static byte[] decodificar(String texto) {
    return Base64.getUrlDecoder().decode(texto);
  }

  static KeyPair generarPar() throws GeneralSecurityException {
    KeyPairGenerator generador = KeyPairGenerator.getInstance("EC");
    generador.initialize(new ECGenParameterSpec("secp256r1"));
    return generador.generateKeyPair();
  }

  /** Punto sin comprimir (65 bytes), como lo usan el navegador y los servicios de push. */
  static byte[] bytesPublica(PublicKey clave) {
    ECPoint punto = ((ECPublicKey) clave).getW();
    byte[] salida = new byte[65];
    salida[0] = 4;
    System.arraycopy(fijo(punto.getAffineX()), 0, salida, 1, 32);
    System.arraycopy(fijo(punto.getAffineY()), 0, salida, 33, 32);
    return salida;
  }

  static byte[] bytesPrivada(PrivateKey clave) {
    return fijo(((ECPrivateKey) clave).getS());
  }

  static PublicKey publica(byte[] punto) throws GeneralSecurityException {
    ECPoint w = new ECPoint(new BigInteger(1, Arrays.copyOfRange(punto, 1, 33)),
        new BigInteger(1, Arrays.copyOfRange(punto, 33, 65)));
    return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(w, curva()));
  }

  static PrivateKey privada(byte[] escalar) throws GeneralSecurityException {
    return KeyFactory.getInstance("EC").generatePrivate(new ECPrivateKeySpec(new BigInteger(1, escalar), curva()));
  }

  /** Cuerpo aes128gcm de un solo registro. {@code efimero} y {@code sal} son nuevos en cada envío. */
  static byte[] cifrar(byte[] mensaje, byte[] p256dh, byte[] auth, KeyPair efimero, byte[] sal)
      throws GeneralSecurityException {
    byte[] emisor = bytesPublica(efimero.getPublic());
    KeyAgreement acuerdo = KeyAgreement.getInstance("ECDH");
    acuerdo.init(efimero.getPrivate());
    acuerdo.doPhase(publica(p256dh), true);

    byte[] ikm = hmac(hmac(auth, acuerdo.generateSecret()),
        unir(texto("WebPush: info\0"), p256dh, emisor, new byte[]{1}));
    byte[] prk = hmac(sal, ikm);
    byte[] cek = Arrays.copyOf(hmac(prk, texto("Content-Encoding: aes128gcm\0\1")), 16);
    byte[] nonce = Arrays.copyOf(hmac(prk, texto("Content-Encoding: nonce\0\1")), 12);

    Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
    aes.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
    byte[] cifrado = aes.doFinal(unir(mensaje, new byte[]{2}));

    return unir(sal, ByteBuffer.allocate(4).putInt(4096).array(), new byte[]{(byte) emisor.length}, emisor, cifrado);
  }

  /** Cabecera Authorization con la que el servicio de push reconoce a este servidor. */
  static String vapid(String origen, String contacto, String vence, String publica, PrivateKey privada)
      throws GeneralSecurityException {
    String datos = codificar(texto("{\"typ\":\"JWT\",\"alg\":\"ES256\"}")) + "."
        + codificar(texto("{\"aud\":\"" + origen + "\",\"exp\":" + vence + ",\"sub\":\"" + contacto + "\"}"));
    Signature firma = Signature.getInstance("SHA256withECDSAinP1363Format");
    firma.initSign(privada);
    firma.update(texto(datos));
    return "vapid t=" + datos + "." + codificar(firma.sign()) + ", k=" + publica;
  }

  private static ECParameterSpec curva() throws GeneralSecurityException {
    AlgorithmParameters parametros = AlgorithmParameters.getInstance("EC");
    parametros.init(new ECGenParameterSpec("secp256r1"));
    return parametros.getParameterSpec(ECParameterSpec.class);
  }

  private static byte[] fijo(BigInteger numero) {
    byte[] origen = numero.toByteArray();
    byte[] salida = new byte[32];
    int largo = Math.min(origen.length, 32);
    System.arraycopy(origen, origen.length - largo, salida, 32 - largo, largo);
    return salida;
  }

  private static byte[] hmac(byte[] clave, byte[] datos) throws GeneralSecurityException {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(clave, "HmacSHA256"));
    return mac.doFinal(datos);
  }

  private static byte[] texto(String s) {
    return s.getBytes(StandardCharsets.UTF_8);
  }

  private static byte[] unir(byte[]... partes) {
    ByteArrayOutputStream salida = new ByteArrayOutputStream();
    for (byte[] parte : partes) salida.writeBytes(parte);
    return salida.toByteArray();
  }
}
