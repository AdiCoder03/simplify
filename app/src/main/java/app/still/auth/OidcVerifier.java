package app.still.auth;

import org.json.*;
import java.security.*;
import java.security.spec.RSAPublicKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Public-client OIDC validation; never trusts an unsigned decoded JWT. */
public final class OidcVerifier {
    public static JSONObject verify(String jwt,String client,String nonce,JSONObject jwks,long nowSeconds) throws Exception {
        if(jwt==null||jwt.length()>24000) throw new SecurityException("Invalid identity token");
        String[] parts=jwt.split("\\.",-1); if(parts.length!=3) throw new SecurityException("Invalid identity token");
        JSONObject header=new JSONObject(new String(Base64.getUrlDecoder().decode(parts[0]),StandardCharsets.UTF_8));
        if(!header.optString("alg").equals("RS256")||header.has("crit")) throw new SecurityException("Unsupported identity signature");
        JSONObject key=null; JSONArray keys=jwks.getJSONArray("keys");
        for(int i=0;i<keys.length();i++) { JSONObject candidate=keys.getJSONObject(i); if(candidate.optString("kid").equals(header.getString("kid"))&&candidate.optString("kty").equals("RSA")&&candidate.optString("use","sig").equals("sig")&&candidate.optString("alg","RS256").equals("RS256")) { key=candidate; break; } }
        if(key==null) throw new SecurityException("Unknown identity signing key");
        BigInteger modulus=new BigInteger(1,Base64.getUrlDecoder().decode(key.getString("n"))),exponent=new BigInteger(1,Base64.getUrlDecoder().decode(key.getString("e")));
        if(modulus.bitLength()<2048) throw new SecurityException("Weak identity signing key");
        PublicKey publicKey=KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus,exponent));
        Signature verifier=Signature.getInstance("SHA256withRSA"); verifier.initVerify(publicKey); verifier.update((parts[0]+"."+parts[1]).getBytes(StandardCharsets.US_ASCII));
        if(!verifier.verify(Base64.getUrlDecoder().decode(parts[2]))) throw new SecurityException("Identity signature did not verify");
        JSONObject claims=new JSONObject(new String(Base64.getUrlDecoder().decode(parts[1]),StandardCharsets.UTF_8));
        if(!claims.getString("iss").equals("https://auth.openai.com")||claims.getString("sub").isBlank()) throw new SecurityException("Identity issuer mismatch");
        Object aud=claims.get("aud"); boolean audience=client.equals(aud);
        if(aud instanceof JSONArray) { JSONArray values=(JSONArray)aud; for(int i=0;i<values.length();i++) audience|=client.equals(values.getString(i)); if(values.length()>1&&!client.equals(claims.optString("azp"))) throw new SecurityException("Identity authorized-party mismatch"); }
        if(!audience) throw new SecurityException("Identity audience mismatch");
        if(claims.getLong("exp")<nowSeconds-30||claims.optLong("iat",nowSeconds)>nowSeconds+60||claims.optLong("nbf",0)>nowSeconds+30) throw new SecurityException("Identity token is outside its validity period");
        if(!MessageDigest.isEqual(nonce.getBytes(StandardCharsets.UTF_8),claims.getString("nonce").getBytes(StandardCharsets.UTF_8))) throw new SecurityException("Identity nonce mismatch");
        return claims;
    }
}
