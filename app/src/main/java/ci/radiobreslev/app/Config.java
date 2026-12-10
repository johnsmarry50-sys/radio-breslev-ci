package ci.radiobreslev.app;

/** Adresses et clés de Radio Breslev Côte d’Ivoire (reprises de la version 126). */
final class Config {
    private Config() {}

    /** Liste de lecture RadioKing : elle donne l’adresse réelle du flux du direct. */
    static final String STREAM_PLAYLIST = "https://api.radioking.io/radio/930386/listen.m3u";

    /** Titre en cours de diffusion (titre, artiste, pochette, début et fin). */
    static final String TRACK_CURRENT = "https://api.radioking.io/widget/radio/breslev-cote-divoire/track/current";

    static final String USER_AGENT = "RadioBreslevCI/4.0 (Android)";

    /** Seuls ces serveurs peuvent être appelés par l’interface à travers le pont natif. */
    private static final String[] FETCH_HOSTS = {"www.sefaria.org", "sefaria.org", "api.radioking.io"};

    static boolean fetchAllowed(String host) {
        if (host == null) return false;
        for (String h : FETCH_HOSTS) if (h.equalsIgnoreCase(host)) return true;
        return false;
    }
}
