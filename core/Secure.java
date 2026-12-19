package org.zamcan.zamlink;

import java.security.*;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Locale;
import javax.net.ssl.*;

/** Local TLS only. The pairing screen verifies the ephemeral conversation out of band. */
public final class Secure {
    public static SSLContext server(KeyStore ks, char[] password) throws Exception {
        KeyManagerFactory km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        km.init(ks,password);
        SSLContext c=SSLContext.getInstance("TLS");
        c.init(km.getKeyManagers(),null,null);
        return c;
    }
    static SSLContext client() throws Exception {
        X509TrustManager local=new X509TrustManager(){
            public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
            public void checkClientTrusted(X509Certificate[] x,String t)throws CertificateException{
                throw new CertificateException("No inbound certificate login");
            }
            // Provisional ONLY. No app data or permissions until confirmation on both displays.
            public void checkServerTrusted(X509Certificate[] chain,String auth)throws CertificateException{
                if(chain==null || chain.length!=1)throw new CertificateException("Expected one device key");
                X509Certificate cert=chain[0];
                cert.checkValidity();
                try {cert.verify(cert.getPublicKey());}
                catch(GeneralSecurityException e){throw new CertificateException(e);}
            }
        };
        SSLContext c=SSLContext.getInstance("TLS");
        c.init(null,new TrustManager[]{local},null);
        return c;
    }
    static String comparison(SSLSession s,boolean host,byte[] client,byte[] server)throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        md.update((host ? s.getLocalCertificates() : s.getPeerCertificates())[0].getEncoded());
        md.update(client); md.update(server);
        StringBuilder code=new StringBuilder();
        for(byte b:md.digest()) {
            if(code.length()==14)break;
            if(code.length()==4||code.length()==9)code.append(" ");
            code.append(String.format(Locale.ROOT,"%02X",b&255));
        }
        return code.toString();
    }
}
