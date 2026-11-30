package com.playmatch.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Cliente ligero compatible con S3 (Railway Buckets / R2 / AWS S3) usando firma AWS SigV4 nativa en Java 21,
 * con respaldo automático en disco local (data/uploads) cuando no hay bucket configurado.
 */
public class ServicioAlmacenamientoS3 {

    private static final DateTimeFormatter AMZ_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter DATE_STAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public static class ObjetoMedia {
        public final byte[] bytes;
        public final String contentType;

        public ObjetoMedia(byte[] bytes, String contentType) {
            this.bytes = bytes;
            this.contentType = contentType;
        }
    }

    public static String subirObjeto(ConfiguracionDB cfg, String key, byte[] bytes, String contentType) throws IOException {
        String cleanKey = limpiarKey(key);
        if (cfg != null && cfg.isS3Configured()) {
            try {
                if (putS3(cfg, cleanKey, bytes, contentType)) {
                    return "S3_BUCKET";
                }
            } catch (Exception e) {
                System.err.println("[S3] Error subiendo objeto a bucket (" + e.getMessage() + "), usando respaldo local.");
            }
        }
        Path localPath = Paths.get("data", "uploads", cleanKey);
        Files.createDirectories(localPath.getParent());
        Files.write(localPath, bytes);
        return "LOCAL_DISK";
    }

    public static ObjetoMedia descargarObjeto(ConfiguracionDB cfg, String key) {
        String cleanKey = limpiarKey(key);
        if (cleanKey.isEmpty() || cleanKey.contains("..")) return null;

        if (cfg != null && cfg.isS3Configured()) {
            try {
                ObjetoMedia s3Obj = getS3(cfg, cleanKey);
                if (s3Obj != null) return s3Obj;
            } catch (Exception e) {
                System.err.println("[S3] Error leyendo objeto de bucket: " + e.getMessage());
            }
        }

        File localFile = new File("data/uploads/" + cleanKey);
        if (localFile.exists() && localFile.isFile()) {
            try {
                byte[] bytes = Files.readAllBytes(localFile.toPath());
                return new ObjetoMedia(bytes, inferirContentType(cleanKey));
            } catch (IOException ignored) {}
        }
        return null;
    }

    private static boolean putS3(ConfiguracionDB cfg, String key, byte[] payload, String contentType) throws Exception {
        String endpoint = normalizarEndpoint(cfg.getS3Endpoint());
        String bucket = cfg.getS3Bucket().trim();
        String region = cfg.getS3Region().trim();
        URI targetUri = URI.create(endpoint + "/" + bucket + "/" + key);

        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        String amzDate = AMZ_DATE_FMT.format(now);
        String dateStamp = DATE_STAMP_FMT.format(now);
        String payloadHash = sha256Hex(payload);
        String host = targetUri.getHost() + (targetUri.getPort() > 0 ? ":" + targetUri.getPort() : "");
        String canonicalUri = targetUri.getRawPath();

        String canonicalHeaders = "content-type:" + contentType + "\n" +
                "host:" + host + "\n" +
                "x-amz-content-sha256:" + payloadHash + "\n" +
                "x-amz-date:" + amzDate + "\n";
        String signedHeaders = "content-type;host;x-amz-content-sha256;x-amz-date";

        String authorization = construirAuthHeader(
                cfg.getS3AccessKeyId().trim(),
                cfg.getS3SecretAccessKey().trim(),
                region,
                dateStamp,
                amzDate,
                "PUT",
                canonicalUri,
                canonicalHeaders,
                signedHeaders,
                payloadHash
        );

        HttpURLConnection conn = (HttpURLConnection) targetUri.toURL().openConnection();
        conn.setRequestMethod("PUT");
        conn.setRequestProperty("Content-Type", contentType);
        conn.setRequestProperty("Host", host);
        conn.setRequestProperty("x-amz-content-sha256", payloadHash);
        conn.setRequestProperty("x-amz-date", amzDate);
        conn.setRequestProperty("Authorization", authorization);
        conn.setDoOutput(true);
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload);
        }
        int code = conn.getResponseCode();
        if (code >= 200 && code < 300) return true;
        System.err.println("[S3] PUT devolvió HTTP " + code);
        return false;
    }

    private static ObjetoMedia getS3(ConfiguracionDB cfg, String key) throws Exception {
        String endpoint = normalizarEndpoint(cfg.getS3Endpoint());
        String bucket = cfg.getS3Bucket().trim();
        String region = cfg.getS3Region().trim();
        URI targetUri = URI.create(endpoint + "/" + bucket + "/" + key);

        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        String amzDate = AMZ_DATE_FMT.format(now);
        String dateStamp = DATE_STAMP_FMT.format(now);
        String payloadHash = sha256Hex(new byte[0]);
        String host = targetUri.getHost() + (targetUri.getPort() > 0 ? ":" + targetUri.getPort() : "");
        String canonicalUri = targetUri.getRawPath();

        String canonicalHeaders = "host:" + host + "\n" +
                "x-amz-content-sha256:" + payloadHash + "\n" +
                "x-amz-date:" + amzDate + "\n";
        String signedHeaders = "host;x-amz-content-sha256;x-amz-date";

        String authorization = construirAuthHeader(
                cfg.getS3AccessKeyId().trim(),
                cfg.getS3SecretAccessKey().trim(),
                region,
                dateStamp,
                amzDate,
                "GET",
                canonicalUri,
                canonicalHeaders,
                signedHeaders,
                payloadHash
        );

        HttpURLConnection conn = (HttpURLConnection) targetUri.toURL().openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Host", host);
        conn.setRequestProperty("x-amz-content-sha256", payloadHash);
        conn.setRequestProperty("x-amz-date", amzDate);
        conn.setRequestProperty("Authorization", authorization);
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(10000);

        int code = conn.getResponseCode();
        if (code >= 200 && code < 300) {
            byte[] bytes = conn.getInputStream().readAllBytes();
            String ct = conn.getContentType();
            if (ct == null || ct.isEmpty()) ct = inferirContentType(key);
            return new ObjetoMedia(bytes, ct);
        }
        return null;
    }

    private static String construirAuthHeader(
            String accessKey, String secretKey, String region, String dateStamp, String amzDate,
            String method, String canonicalUri, String canonicalHeaders, String signedHeaders, String payloadHash) throws Exception {
        String canonicalRequest = method + "\n" +
                canonicalUri + "\n" +
                "\n" +
                canonicalHeaders + "\n" +
                signedHeaders + "\n" +
                payloadHash;
        String credentialScope = dateStamp + "/" + region + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n" +
                amzDate + "\n" +
                credentialScope + "\n" +
                sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
        byte[] signingKey = getSignatureKey(secretKey, dateStamp, region, "s3");
        String signature = bytesToHex(hmacSha256(signingKey, stringToSign));
        return "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + credentialScope +
                ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;
    }

    private static byte[] getSignatureKey(String key, String dateStamp, String regionName, String serviceName) throws Exception {
        byte[] kSecret = ("AWS4" + key).getBytes(StandardCharsets.UTF_8);
        byte[] kDate = hmacSha256(kSecret, dateStamp);
        byte[] kRegion = hmacSha256(kDate, regionName);
        byte[] kService = hmacSha256(kRegion, serviceName);
        return hmacSha256(kService, "aws4_request");
    }

    private static byte[] hmacSha256(byte[] key, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256Hex(byte[] data) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        return bytesToHex(md.digest(data));
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String normalizarEndpoint(String raw) {
        String e = raw.trim();
        if (!e.startsWith("http://") && !e.startsWith("https://")) {
            e = "https://" + e;
        }
        return e.endsWith("/") ? e.substring(0, e.length() - 1) : e;
    }

    private static String limpiarKey(String key) {
        if (key == null) return "";
        String k = key.trim().replace("\\", "/");
        while (k.startsWith("/")) k = k.substring(1);
        return k;
    }

    public static String inferirContentType(String key) {
        String lower = key.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".webm")) return "video/webm";
        return "application/octet-stream";
    }
}
