package ci.radiobreslev.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Petites requêtes HTTP (API Sefaria, API RadioKing, liste de lecture du flux). */
final class Net {
    private Net() {}

    static final class Result {
        int status;
        String body = "";
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", Config.USER_AGENT);
        c.setRequestProperty("Accept", "application/json, text/plain, */*");
        return c;
    }

    static Result get(String url, int maxBytes) throws IOException {
        HttpURLConnection c = open(url);
        try {
            Result r = new Result();
            r.status = c.getResponseCode();
            InputStream in = r.status >= 400 ? c.getErrorStream() : c.getInputStream();
            r.body = in == null ? "" : read(in, maxBytes);
            return r;
        } finally {
            c.disconnect();
        }
    }

    /**
     * Lit la liste de lecture RadioKing et renvoie la première adresse de flux.
     * Si le serveur renvoie directement de l’audio, l’adresse finale est renvoyée.
     * Renvoie null si le réseau ne répond pas.
     */
    static String resolveStream(String playlistUrl) {
        HttpURLConnection c = null;
        try {
            c = open(playlistUrl);
            int code = c.getResponseCode();
            if (code >= 400) return null;
            String type = c.getContentType();
            if (type != null) {
                String t = type.toLowerCase();
                if (t.startsWith("audio/") && !t.contains("mpegurl") && !t.contains("x-scpls")) {
                    return c.getURL().toString();
                }
            }
            String body = read(c.getInputStream(), 64 * 1024);
            for (String line : body.split("\\r?\\n")) {
                String l = line.trim();
                if (l.startsWith("File") && l.contains("=")) l = l.substring(l.indexOf('=') + 1).trim();
                if (l.startsWith("https://") || l.startsWith("http://")) return l;
            }
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String read(InputStream in, int maxBytes) throws IOException {
        try (InputStream is = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = is.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > maxBytes) break;
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
